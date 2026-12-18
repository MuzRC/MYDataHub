use csv::{ByteRecord, ReaderBuilder};
use serde::{Deserialize, Serialize};
use std::collections::HashMap;
use std::fs::File;
use std::io::{BufReader, BufWriter};
use std::sync::{Mutex, OnceLock};

#[derive(Serialize, Deserialize, Clone)]
pub struct RankedCount {
    pub name: String,
    pub count: usize,
    pub share_pct: f64,
}

#[derive(Serialize, Deserialize, Clone)]
pub struct VehicleModelStat {
    pub maker: String,
    pub model: String,
    pub primary_fuel: String,
    pub count: usize,
    pub share_pct: f64,
}

#[derive(Serialize, Deserialize, Clone)]
pub struct VehiclesSummary {
    pub ok: bool,
    pub error: String,
    pub year_tag: String,
    pub state_filter: String,
    pub latest_date: String,
    pub total_registrations: usize,
    pub ev_count: usize,
    pub hybrid_count: usize,
    pub top_makers: Vec<RankedCount>,
    pub top_models: Vec<VehicleModelStat>,
    pub fuel_breakdown: Vec<RankedCount>,
    pub type_breakdown: Vec<RankedCount>,
    pub state_breakdown: Vec<RankedCount>,
}

#[derive(Serialize, Deserialize, Clone)]
struct VehiclesIndexDisk {
    summary: VehiclesSummary,
    all_models: Vec<VehicleModelStat>,
}

static VEHICLE_CACHE: OnceLock<Mutex<Option<(String, VehiclesIndexDisk)>>> = OnceLock::new();

fn cache_slot() -> &'static Mutex<Option<(String, VehiclesIndexDisk)>> {
    VEHICLE_CACHE.get_or_init(|| Mutex::new(None))
}

fn normalize_state(raw: &str) -> String {
    raw.trim()
        .to_lowercase()
        .replace("w.p.", "")
        .replace("wp ", "")
        .replace("wilayah persekutuan", "")
        .chars()
        .filter(|c| c.is_alphanumeric())
        .collect()
}

fn find_byte_col(headers: &ByteRecord, candidates: &[&str]) -> Option<usize> {
    for (idx, h) in headers.iter().enumerate() {
        let s = String::from_utf8_lossy(h);
        let clean = s.trim().trim_start_matches('\u{feff}').to_lowercase();
        if candidates.iter().any(|c| clean == *c) {
            return Some(idx);
        }
    }
    None
}

fn byte_str<'a>(record: &'a ByteRecord, idx: Option<usize>) -> &'a str {
    idx.and_then(|i| record.get(i))
        .and_then(|b| std::str::from_utf8(b).ok())
        .map(|s| s.trim())
        .unwrap_or("")
}

fn map_to_ranked(map: HashMap<String, usize>, total: usize, limit: usize) -> Vec<RankedCount> {
    let mut vec: Vec<(String, usize)> = map.into_iter().collect();
    vec.sort_by(|a, b| b.1.cmp(&a.1).then_with(|| a.0.cmp(&b.0)));
    if limit > 0 && vec.len() > limit {
        vec.truncate(limit);
    }
    let denom = total.max(1) as f64;
    vec.into_iter()
        .map(|(name, count)| RankedCount {
            name,
            count,
            share_pct: ((count as f64 / denom) * 1000.0).round() / 10.0,
        })
        .collect()
}

fn error_summary(year_tag: &str, state_filter: &str, msg: &str) -> String {
    let s = VehiclesSummary {
        ok: false,
        error: msg.to_string(),
        year_tag: year_tag.to_string(),
        state_filter: state_filter.to_string(),
        latest_date: String::new(),
        total_registrations: 0,
        ev_count: 0,
        hybrid_count: 0,
        top_makers: Vec::new(),
        top_models: Vec::new(),
        fuel_breakdown: Vec::new(),
        type_breakdown: Vec::new(),
        state_breakdown: Vec::new(),
    };
    serde_json::to_string(&s).unwrap_or_else(|_| r#"{"ok":false,"error":"serialize"}"#.to_string())
}

/// Streams JPJ `cars_YYYY.csv` using ByteRecord and builds a compact summary + model search index.
pub fn build_vehicles_summary(
    csv_path: &str,
    state_filter: &str,
    year_tag: &str,
    output_index_path: &str,
) -> String {
    let file = match File::open(csv_path) {
        Ok(f) => f,
        Err(e) => return error_summary(year_tag, state_filter, &format!("Open CSV failed: {}", e)),
    };

    let mut rdr = ReaderBuilder::new()
        .flexible(true)
        .from_reader(BufReader::with_capacity(64 * 1024, file));

    let headers = match rdr.byte_headers() {
        Ok(h) => h.clone(),
        Err(e) => return error_summary(year_tag, state_filter, &format!("Read CSV header failed: {}", e)),
    };

    let col_date = find_byte_col(&headers, &["date_reg", "date"]);
    let col_type = find_byte_col(&headers, &["type", "vehicle_type"]);
    let col_maker = find_byte_col(&headers, &["maker", "make"]);
    let col_model = find_byte_col(&headers, &["model"]);
    let col_fuel = find_byte_col(&headers, &["fuel"]);
    let col_state = find_byte_col(&headers, &["state"]);

    let target_state_norm = normalize_state(state_filter);

    let mut total: usize = 0;
    let mut ev_count: usize = 0;
    let mut hybrid_count: usize = 0;
    let mut latest_date = String::new();

    let mut makers_map: HashMap<String, usize> = HashMap::new();
    let mut fuels_map: HashMap<String, usize> = HashMap::new();
    let mut types_map: HashMap<String, usize> = HashMap::new();
    let mut states_map: HashMap<String, usize> = HashMap::new();
    // (maker, model) -> (count, fuel_label)
    let mut models_map: HashMap<(String, String), (usize, String)> = HashMap::new();

    let mut rec = ByteRecord::new();

    while let Ok(has_row) = rdr.read_byte_record(&mut rec) {
        if !has_row {
            break;
        }

        let st_raw = byte_str(&rec, col_state);
        if !target_state_norm.is_empty() && normalize_state(st_raw) != target_state_norm {
            continue;
        }

        total += 1;

        let dt = byte_str(&rec, col_date);
        if dt > latest_date.as_str() {
            latest_date = dt.to_string();
        }

        let maker_raw = byte_str(&rec, col_maker);
        let maker = if maker_raw.is_empty() { "Lain-lain" } else { maker_raw };
        *makers_map.entry(maker.to_string()).or_insert(0) += 1;

        let model_raw = byte_str(&rec, col_model);
        let fuel_raw = byte_str(&rec, col_fuel);
        let fuel_lower = fuel_raw.to_lowercase();
        let fuel_display = match fuel_lower.as_str() {
            "petrol" => "Petrol",
            "diesel" | "greendiesel" => "Diesel",
            "electric" => {
                ev_count += 1;
                "Elektrik (EV)"
            }
            "hybrid_petrol" | "hybrid_diesel" | "hybrid" => {
                hybrid_count += 1;
                "Hibrid"
            }
            "" => "Lain-lain",
            _ => fuel_raw,
        };
        *fuels_map.entry(fuel_display.to_string()).or_insert(0) += 1;

        let type_raw = byte_str(&rec, col_type);
        if !type_raw.is_empty() {
            *types_map.entry(type_raw.to_string()).or_insert(0) += 1;
        }

        if !st_raw.is_empty() {
            *states_map.entry(st_raw.to_string()).or_insert(0) += 1;
        }

        if !model_raw.is_empty() {
            let key = (maker.to_string(), model_raw.to_string());
            let entry = models_map
                .entry(key)
                .or_insert_with(|| (0, fuel_display.to_string()));
            entry.0 += 1;
        }
    }

    if total == 0 {
        return error_summary(year_tag, state_filter, "Tiada rekod pendaftaran ditemui untuk penapis ini.");
    }

    let denom = total.max(1) as f64;
    let mut all_models: Vec<VehicleModelStat> = models_map
        .into_iter()
        .map(|((maker, model), (count, primary_fuel))| VehicleModelStat {
            maker,
            model,
            primary_fuel,
            count,
            share_pct: ((count as f64 / denom) * 1000.0).round() / 10.0,
        })
        .collect();

    all_models.sort_by(|a, b| b.count.cmp(&a.count).then_with(|| a.maker.cmp(&b.maker)));

    let top_models: Vec<VehicleModelStat> = all_models.iter().take(30).cloned().collect();

    let summary = VehiclesSummary {
        ok: true,
        error: String::new(),
        year_tag: year_tag.to_string(),
        state_filter: state_filter.to_string(),
        latest_date,
        total_registrations: total,
        ev_count,
        hybrid_count,
        top_makers: map_to_ranked(makers_map, total, 20),
        top_models,
        fuel_breakdown: map_to_ranked(fuels_map, total, 10),
        type_breakdown: map_to_ranked(types_map, total, 10),
        state_breakdown: map_to_ranked(states_map, total, 16),
    };

    let disk = VehiclesIndexDisk {
        summary: summary.clone(),
        all_models,
    };

    let tmp_path = format!("{}.tmp", output_index_path);
    let write_res = File::create(&tmp_path).and_then(|f| {
        serde_json::to_writer(BufWriter::new(f), &disk)
            .map_err(|e| std::io::Error::new(std::io::ErrorKind::Other, e))
    });

    if let Err(e) = write_res {
        let _ = std::fs::remove_file(&tmp_path);
        return error_summary(year_tag, state_filter, &format!("Write index failed: {}", e));
    }

    if let Err(e) = std::fs::rename(&tmp_path, output_index_path) {
        let _ = std::fs::remove_file(&tmp_path);
        return error_summary(year_tag, state_filter, &format!("Rename index failed: {}", e));
    }

    if let Ok(mut guard) = cache_slot().lock() {
        *guard = Some((output_index_path.to_string(), disk));
    }

    serde_json::to_string(&summary).unwrap_or_else(|_| r#"{"ok":true}"#.to_string())
}

fn with_loaded_vehicles<F, R>(index_path: &str, default_val: R, f: F) -> R
where
    F: FnOnce(&VehiclesIndexDisk) -> R,
{
    let mut guard = match cache_slot().lock() {
        Ok(g) => g,
        Err(poisoned) => poisoned.into_inner(),
    };

    let needs_load = match guard.as_ref() {
        Some((p, _)) => p != index_path,
        None => true,
    };

    if needs_load {
        let file = match File::open(index_path) {
            Ok(fl) => fl,
            Err(_) => return default_val,
        };
        let parsed: VehiclesIndexDisk = match serde_json::from_reader(BufReader::new(file)) {
            Ok(idx) => idx,
            Err(_) => return default_val,
        };
        *guard = Some((index_path.to_string(), parsed));
    }

    match guard.as_ref() {
        Some((_, idx)) => f(idx),
        None => default_val,
    }
}

pub fn get_vehicles_summary(index_path: &str) -> String {
    with_loaded_vehicles(index_path, r#"{"ok":false,"error":"not_found"}"#.to_string(), |idx| {
        serde_json::to_string(&idx.summary)
            .unwrap_or_else(|_| r#"{"ok":false,"error":"serialize"}"#.to_string())
    })
}

pub fn search_vehicle_models(index_path: &str, query: &str, limit: usize) -> String {
    with_loaded_vehicles(index_path, "[]".to_string(), |idx| {
        let terms: Vec<String> = query
            .split_whitespace()
            .map(|t| t.to_lowercase())
            .filter(|t| !t.is_empty())
            .collect();

        let max_items = if limit == 0 { 60 } else { limit };
        let mut out: Vec<&VehicleModelStat> = Vec::with_capacity(max_items.min(idx.all_models.len()));

        for item in &idx.all_models {
            if out.len() >= max_items {
                break;
            }
            if terms.is_empty() {
                out.push(item);
                continue;
            }
            let hay = format!(
                "{} {} {}",
                item.maker.to_lowercase(),
                item.model.to_lowercase(),
                item.primary_fuel.to_lowercase()
            );
            if terms.iter().all(|t| hay.contains(t.as_str())) {
                out.push(item);
            }
        }

        serde_json::to_string(&out).unwrap_or_else(|_| "[]".to_string())
    })
}
