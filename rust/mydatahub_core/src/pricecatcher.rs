use csv::{ByteRecord, ReaderBuilder};
use serde::{Deserialize, Serialize};
use std::collections::{BTreeSet, HashMap};
use std::fs::File;
use std::io::{BufReader, BufWriter};
use std::sync::{Mutex, OnceLock};

#[derive(Serialize, Deserialize, Clone)]
pub struct IndexedItem {
    pub item_code: String,
    pub item_name: String,
    pub unit: String,
    pub item_group: String,
    pub item_category: String,
}

#[derive(Serialize, Deserialize, Clone)]
pub struct IndexedPremise {
    pub premise_code: String,
    pub premise_name: String,
    pub address: String,
    pub premise_type: String,
    pub state: String,
    pub district: String,
}

#[derive(Serialize, Deserialize, Clone)]
pub struct IndexedQuote {
    pub item_code: String,
    pub premise_code: String,
    pub price: f64,
    pub date: String,
}

#[derive(Serialize, Deserialize, Clone)]
pub struct PriceCatcherIndexMeta {
    pub ok: bool,
    pub error: String,
    pub state: String,
    pub latest_date: String,
    pub total_items: usize,
    pub total_premises: usize,
    pub total_quotes: usize,
    pub categories: Vec<String>,
    pub districts: Vec<String>,
}

#[derive(Serialize, Deserialize, Clone)]
struct PriceCatcherIndex {
    meta: PriceCatcherIndexMeta,
    items: HashMap<String, IndexedItem>,
    premises: HashMap<String, IndexedPremise>,
    quotes: Vec<IndexedQuote>,
}

#[derive(Serialize)]
struct SearchItemResult {
    item_code: String,
    item_name: String,
    unit: String,
    item_group: String,
    item_category: String,
    min_price: f64,
    max_price: f64,
    avg_price: f64,
    store_count: usize,
    cheapest_premise: String,
    cheapest_district: String,
    latest_date: String,
}

#[derive(Serialize)]
struct StoreQuoteResult {
    premise_code: String,
    premise_name: String,
    address: String,
    premise_type: String,
    state: String,
    district: String,
    price: f64,
    date: String,
}

static INDEX_CACHE: OnceLock<Mutex<Option<(String, PriceCatcherIndex)>>> = OnceLock::new();

fn cache_slot() -> &'static Mutex<Option<(String, PriceCatcherIndex)>> {
    INDEX_CACHE.get_or_init(|| Mutex::new(None))
}

fn normalize_code(raw: &str) -> String {
    let trimmed = raw.trim().trim_start_matches('\u{feff}');
    if let Some(stripped) = trimmed.strip_suffix(".0") {
        stripped.to_string()
    } else {
        trimmed.to_string()
    }
}

fn normalize_state(raw: &str) -> String {
    let lower = raw
        .trim()
        .to_lowercase()
        .replace("w.p.", "")
        .replace("wp ", "")
        .replace("wilayah persekutuan", "");
    lower
        .chars()
        .filter(|c| c.is_alphanumeric())
        .collect()
}

fn normalize_text(raw: &str) -> String {
    raw.trim().to_lowercase()
}

fn find_col(headers: &csv::StringRecord, candidates: &[&str]) -> Option<usize> {
    for (idx, h) in headers.iter().enumerate() {
        let clean = h.trim().trim_start_matches('\u{feff}').to_lowercase();
        if candidates.iter().any(|c| clean == *c) {
            return Some(idx);
        }
    }
    None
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

fn field_str(record: &csv::StringRecord, idx: Option<usize>) -> String {
    idx.and_then(|i| record.get(i))
        .map(|s| s.trim().to_string())
        .unwrap_or_default()
}

fn error_meta(state: &str, msg: &str) -> String {
    let meta = PriceCatcherIndexMeta {
        ok: false,
        error: msg.to_string(),
        state: state.to_string(),
        latest_date: String::new(),
        total_items: 0,
        total_premises: 0,
        total_quotes: 0,
        categories: Vec::new(),
        districts: Vec::new(),
    };
    serde_json::to_string(&meta).unwrap_or_else(|_| r#"{"ok":false,"error":"serialize"}"#.to_string())
}

/// Streams lookup_item.csv, lookup_premise.csv, and pricecatcher_YYYY-MM.csv,
/// keeping only the latest price per (item, premise) for the requested Malaysian state.
/// Saves compact JSON index to `output_index_path` and primes RAM cache.
pub fn build_index(
    items_csv_path: &str,
    premises_csv_path: &str,
    prices_csv_path: &str,
    state_filter: &str,
    output_index_path: &str,
) -> String {
    let target_state_norm = normalize_state(state_filter);

    // 1. Load lookup_item.csv
    let mut all_items: HashMap<String, IndexedItem> = HashMap::new();
    let item_file = match File::open(items_csv_path) {
        Ok(f) => f,
        Err(e) => return error_meta(state_filter, &format!("Open items CSV failed: {}", e)),
    };
    let mut item_rdr = ReaderBuilder::new()
        .flexible(true)
        .from_reader(BufReader::new(item_file));

    let item_headers = match item_rdr.headers() {
        Ok(h) => h.clone(),
        Err(e) => return error_meta(state_filter, &format!("Read items header failed: {}", e)),
    };

    let col_item_code = find_col(&item_headers, &["item_code", "code"]).unwrap_or(0);
    let col_item_name = find_col(&item_headers, &["item", "item_name", "name"]).unwrap_or(1);
    let col_unit = find_col(&item_headers, &["unit"]);
    let col_group = find_col(&item_headers, &["item_group", "group"]);
    let col_cat = find_col(&item_headers, &["item_category", "category"]);

    for rec in item_rdr.records().flatten() {
        let code = normalize_code(rec.get(col_item_code).unwrap_or(""));
        let name = rec.get(col_item_name).unwrap_or("").trim().to_string();
        if code.is_empty() || name.is_empty() {
            continue;
        }
        all_items.insert(
            code.clone(),
            IndexedItem {
                item_code: code,
                item_name: name,
                unit: field_str(&rec, col_unit),
                item_group: field_str(&rec, col_group),
                item_category: field_str(&rec, col_cat),
            },
        );
    }

    // 2. Load lookup_premise.csv filtered to target state
    let mut state_premises: HashMap<String, IndexedPremise> = HashMap::new();
    let premise_file = match File::open(premises_csv_path) {
        Ok(f) => f,
        Err(e) => return error_meta(state_filter, &format!("Open premises CSV failed: {}", e)),
    };
    let mut prem_rdr = ReaderBuilder::new()
        .flexible(true)
        .from_reader(BufReader::new(premise_file));

    let prem_headers = match prem_rdr.headers() {
        Ok(h) => h.clone(),
        Err(e) => return error_meta(state_filter, &format!("Read premises header failed: {}", e)),
    };

    let col_p_code = find_col(&prem_headers, &["premise_code", "code"]).unwrap_or(0);
    let col_p_name = find_col(&prem_headers, &["premise", "premise_name", "name"]).unwrap_or(1);
    let col_p_addr = find_col(&prem_headers, &["address"]);
    let col_p_type = find_col(&prem_headers, &["premise_type", "type"]);
    let col_p_state = find_col(&prem_headers, &["state"]);
    let col_p_dist = find_col(&prem_headers, &["district"]);

    for rec in prem_rdr.records().flatten() {
        let st_raw = field_str(&rec, col_p_state);
        if !target_state_norm.is_empty() && normalize_state(&st_raw) != target_state_norm {
            continue;
        }
        let code = normalize_code(rec.get(col_p_code).unwrap_or(""));
        let name = rec.get(col_p_name).unwrap_or("").trim().to_string();
        if code.is_empty() || name.is_empty() {
            continue;
        }
        state_premises.insert(
            code.clone(),
            IndexedPremise {
                premise_code: code,
                premise_name: name,
                address: field_str(&rec, col_p_addr),
                premise_type: field_str(&rec, col_p_type),
                state: st_raw,
                district: field_str(&rec, col_p_dist),
            },
        );
    }

    if state_premises.is_empty() {
        return error_meta(
            state_filter,
            &format!("Tiada premis ditemui untuk negeri {}", state_filter),
        );
    }

    // 3. Stream pricecatcher_YYYY-MM.csv using ByteRecord (low RAM, high speed)
    // Keep only the latest date's price per (item_code, premise_code)
    let price_file = match File::open(prices_csv_path) {
        Ok(f) => f,
        Err(e) => return error_meta(state_filter, &format!("Open prices CSV failed: {}", e)),
    };
    let mut price_rdr = ReaderBuilder::new()
        .flexible(true)
        .from_reader(BufReader::with_capacity(64 * 1024, price_file));

    let price_headers = match price_rdr.byte_headers() {
        Ok(h) => h.clone(),
        Err(e) => return error_meta(state_filter, &format!("Read prices header failed: {}", e)),
    };

    let col_date = find_byte_col(&price_headers, &["date"]).unwrap_or(0);
    let col_pr_code = find_byte_col(&price_headers, &["premise_code"]).unwrap_or(1);
    let col_it_code = find_byte_col(&price_headers, &["item_code"]).unwrap_or(2);
    let col_price = find_byte_col(&price_headers, &["price"]).unwrap_or(3);

    // Map (item_code, premise_code) -> (date, price)
    let mut latest_quotes: HashMap<(String, String), (String, f64)> = HashMap::new();
    let mut record = ByteRecord::new();
    let mut global_latest_date = String::new();

    while let Ok(has_row) = price_rdr.read_byte_record(&mut record) {
        if !has_row {
            break;
        }

        let prem_bytes = match record.get(col_pr_code) {
            Some(b) => b,
            None => continue,
        };
        let prem_raw = match std::str::from_utf8(prem_bytes) {
            Ok(s) => s,
            Err(_) => continue,
        };
        let prem_code = normalize_code(prem_raw);
        if !state_premises.contains_key(&prem_code) {
            continue;
        }

        let item_bytes = match record.get(col_it_code) {
            Some(b) => b,
            None => continue,
        };
        let item_raw = match std::str::from_utf8(item_bytes) {
            Ok(s) => s,
            Err(_) => continue,
        };
        let item_code = normalize_code(item_raw);
        if !all_items.contains_key(&item_code) {
            continue;
        }

        let price_bytes = match record.get(col_price) {
            Some(b) => b,
            None => continue,
        };
        let price_val: f64 = match std::str::from_utf8(price_bytes)
            .ok()
            .and_then(|s| s.trim().parse::<f64>().ok())
        {
            Some(v) if v > 0.0 && v.is_finite() => v,
            _ => continue,
        };

        let date_str = record
            .get(col_date)
            .and_then(|b| std::str::from_utf8(b).ok())
            .map(|s| s.trim())
            .unwrap_or("");
        if date_str.is_empty() {
            continue;
        }

        if date_str > global_latest_date.as_str() {
            global_latest_date = date_str.to_string();
        }

        let key = (item_code, prem_code);
        match latest_quotes.get_mut(&key) {
            Some((existing_date, existing_price)) => {
                if date_str >= existing_date.as_str() {
                    if date_str != existing_date.as_str() {
                        *existing_date = date_str.to_string();
                    }
                    *existing_price = price_val;
                }
            }
            None => {
                latest_quotes.insert(key, (date_str.to_string(), price_val));
            }
        }
    }

    // 4. Trim items & premises maps to only active ones present in latest_quotes
    let mut used_items: HashMap<String, IndexedItem> = HashMap::new();
    let mut used_premises: HashMap<String, IndexedPremise> = HashMap::new();
    let mut categories_set: BTreeSet<String> = BTreeSet::new();
    let mut districts_set: BTreeSet<String> = BTreeSet::new();
    let mut quotes_vec: Vec<IndexedQuote> = Vec::with_capacity(latest_quotes.len());

    for ((item_code, premise_code), (date, price)) in latest_quotes {
        if let Some(it) = all_items.get(&item_code) {
            if !it.item_group.is_empty() {
                categories_set.insert(it.item_group.clone());
            } else if !it.item_category.is_empty() {
                categories_set.insert(it.item_category.clone());
            }
            used_items.entry(item_code.clone()).or_insert_with(|| it.clone());
        }
        if let Some(pr) = state_premises.get(&premise_code) {
            if !pr.district.is_empty() {
                districts_set.insert(pr.district.clone());
            }
            used_premises.entry(premise_code.clone()).or_insert_with(|| pr.clone());
        }
        quotes_vec.push(IndexedQuote {
            item_code,
            premise_code,
            price,
            date,
        });
    }

    let meta = PriceCatcherIndexMeta {
        ok: true,
        error: String::new(),
        state: state_filter.to_string(),
        latest_date: global_latest_date,
        total_items: used_items.len(),
        total_premises: used_premises.len(),
        total_quotes: quotes_vec.len(),
        categories: categories_set.into_iter().collect(),
        districts: districts_set.into_iter().collect(),
    };

    let index = PriceCatcherIndex {
        meta: meta.clone(),
        items: used_items,
        premises: used_premises,
        quotes: quotes_vec,
    };

    // 5. Persist compact JSON index to disk atomically via temp file
    let tmp_path = format!("{}.tmp", output_index_path);
    let write_res = File::create(&tmp_path).and_then(|f| {
        let writer = BufWriter::new(f);
        serde_json::to_writer(writer, &index)
            .map_err(|e| std::io::Error::new(std::io::ErrorKind::Other, e))
    });

    if let Err(e) = write_res {
        let _ = std::fs::remove_file(&tmp_path);
        return error_meta(state_filter, &format!("Write index failed: {}", e));
    }

    if let Err(e) = std::fs::rename(&tmp_path, output_index_path) {
        let _ = std::fs::remove_file(&tmp_path);
        return error_meta(state_filter, &format!("Rename index failed: {}", e));
    }

    // 6. Prime in-memory cache so subsequent searches take < 1ms
    if let Ok(mut guard) = cache_slot().lock() {
        *guard = Some((output_index_path.to_string(), index));
    }

    serde_json::to_string(&meta).unwrap_or_else(|_| r#"{"ok":true}"#.to_string())
}

fn with_loaded_index<F, R>(index_path: &str, default_val: R, f: F) -> R
where
    F: FnOnce(&PriceCatcherIndex) -> R,
{
    let mut guard = match cache_slot().lock() {
        Ok(g) => g,
        Err(poisoned) => poisoned.into_inner(),
    };

    let needs_load = match guard.as_ref() {
        Some((cached_path, _)) => cached_path != index_path,
        None => true,
    };

    if needs_load {
        let file = match File::open(index_path) {
            Ok(fl) => fl,
            Err(_) => return default_val,
        };
        let reader = BufReader::new(file);
        let parsed: PriceCatcherIndex = match serde_json::from_reader(reader) {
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

pub fn get_index_meta(index_path: &str) -> String {
    with_loaded_index(index_path, r#"{"ok":false,"error":"not_found"}"#.to_string(), |idx| {
        serde_json::to_string(&idx.meta)
            .unwrap_or_else(|_| r#"{"ok":false,"error":"serialize"}"#.to_string())
    })
}

/// Searches indexed PriceCatcher items with multi-word query, category/group filter,
/// optional district filter, and dynamic min/max/avg price aggregation.
/// sort_mode: "cheapest" | "name" | "most_stores"
pub fn search_items(
    index_path: &str,
    query: &str,
    category_filter: &str,
    district_filter: &str,
    sort_mode: &str,
    limit: usize,
) -> String {
    with_loaded_index(index_path, "[]".to_string(), |idx| {
        let query_terms: Vec<String> = query
            .split_whitespace()
            .map(|t| t.to_lowercase())
            .filter(|t| !t.is_empty())
            .collect();
        let cat_norm = normalize_text(category_filter);
        let dist_norm = normalize_text(district_filter);

        // Aggregate stats per matching item_code
        // (min_price, max_price, sum_price, count, cheapest_premise_name, cheapest_district, latest_date)
        struct Agg {
            min_price: f64,
            max_price: f64,
            sum_price: f64,
            count: usize,
            cheapest_premise: String,
            cheapest_district: String,
            latest_date: String,
        }

        let mut agg_map: HashMap<&str, Agg> = HashMap::new();

        for q in &idx.quotes {
            let premise = match idx.premises.get(&q.premise_code) {
                Some(p) => p,
                None => continue,
            };

            if !dist_norm.is_empty() && normalize_text(&premise.district) != dist_norm {
                continue;
            }

            let item = match idx.items.get(&q.item_code) {
                Some(i) => i,
                None => continue,
            };

            if !cat_norm.is_empty() {
                let grp_match = normalize_text(&item.item_group) == cat_norm;
                let cat_match = normalize_text(&item.item_category) == cat_norm;
                if !grp_match && !cat_match {
                    continue;
                }
            }

            if !query_terms.is_empty() {
                let haystack = format!(
                    "{} {} {} {}",
                    item.item_name.to_lowercase(),
                    item.unit.to_lowercase(),
                    item.item_category.to_lowercase(),
                    item.item_group.to_lowercase()
                );
                if !query_terms.iter().all(|term| haystack.contains(term.as_str())) {
                    continue;
                }
            }

            match agg_map.get_mut(q.item_code.as_str()) {
                Some(a) => {
                    if q.price < a.min_price {
                        a.min_price = q.price;
                        a.cheapest_premise = premise.premise_name.clone();
                        a.cheapest_district = premise.district.clone();
                    }
                    if q.price > a.max_price {
                        a.max_price = q.price;
                    }
                    a.sum_price += q.price;
                    a.count += 1;
                    if q.date > a.latest_date {
                        a.latest_date = q.date.clone();
                    }
                }
                None => {
                    agg_map.insert(
                        q.item_code.as_str(),
                        Agg {
                            min_price: q.price,
                            max_price: q.price,
                            sum_price: q.price,
                            count: 1,
                            cheapest_premise: premise.premise_name.clone(),
                            cheapest_district: premise.district.clone(),
                            latest_date: q.date.clone(),
                        },
                    );
                }
            }
        }

        let mut results: Vec<SearchItemResult> = agg_map
            .into_iter()
            .filter_map(|(code, a)| {
                let it = idx.items.get(code)?;
                let avg = if a.count > 0 {
                    a.sum_price / (a.count as f64)
                } else {
                    a.min_price
                };
                Some(SearchItemResult {
                    item_code: it.item_code.clone(),
                    item_name: it.item_name.clone(),
                    unit: it.unit.clone(),
                    item_group: it.item_group.clone(),
                    item_category: it.item_category.clone(),
                    min_price: a.min_price,
                    max_price: a.max_price,
                    avg_price: avg,
                    store_count: a.count,
                    cheapest_premise: a.cheapest_premise,
                    cheapest_district: a.cheapest_district,
                    latest_date: a.latest_date,
                })
            })
            .collect();

        match sort_mode {
            "cheapest" => results.sort_by(|a, b| {
                a.min_price
                    .partial_cmp(&b.min_price)
                    .unwrap_or(std::cmp::Ordering::Equal)
                    .then_with(|| a.item_name.cmp(&b.item_name))
            }),
            "most_stores" => results.sort_by(|a, b| {
                b.store_count
                    .cmp(&a.store_count)
                    .then_with(|| a.item_name.cmp(&b.item_name))
            }),
            _ => results.sort_by(|a, b| a.item_name.cmp(&b.item_name)),
        }

        if limit > 0 && results.len() > limit {
            results.truncate(limit);
        }

        serde_json::to_string(&results).unwrap_or_else(|_| "[]".to_string())
    })
}

/// Returns all stores selling `item_code` (optionally filtered by district), sorted cheapest first.
pub fn get_item_stores(index_path: &str, item_code: &str, district_filter: &str) -> String {
    with_loaded_index(index_path, "[]".to_string(), |idx| {
        let target_code = normalize_code(item_code);
        let dist_norm = normalize_text(district_filter);

        let mut stores: Vec<StoreQuoteResult> = idx
            .quotes
            .iter()
            .filter(|q| q.item_code == target_code)
            .filter_map(|q| {
                let pr = idx.premises.get(&q.premise_code)?;
                if !dist_norm.is_empty() && normalize_text(&pr.district) != dist_norm {
                    return None;
                }
                Some(StoreQuoteResult {
                    premise_code: pr.premise_code.clone(),
                    premise_name: pr.premise_name.clone(),
                    address: pr.address.clone(),
                    premise_type: pr.premise_type.clone(),
                    state: pr.state.clone(),
                    district: pr.district.clone(),
                    price: q.price,
                    date: q.date.clone(),
                })
            })
            .collect();

        stores.sort_by(|a, b| {
            a.price
                .partial_cmp(&b.price)
                .unwrap_or(std::cmp::Ordering::Equal)
                .then_with(|| a.premise_name.cmp(&b.premise_name))
        });

        serde_json::to_string(&stores).unwrap_or_else(|_| "[]".to_string())
    })
}
