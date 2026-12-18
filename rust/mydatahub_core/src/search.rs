use serde_json::Value;

/// Filters a JSON array of objects by case-insensitive substring matching across specified fields.
/// Shared offline search engine for PriceCatcher items, districts, MSIC/MCOICOP codes, and vehicles.
pub fn filter_json_array(json_str: &str, query: &str, fields_csv: &str, limit: usize) -> String {
    let parsed: Value = match serde_json::from_str(json_str) {
        Ok(v) => v,
        Err(_) => return "[]".to_string(),
    };

    let arr = match parsed.as_array() {
        Some(a) => a,
        None => return "[]".to_string(),
    };

    let trimmed_query = query.trim().to_lowercase();
    let fields: Vec<&str> = fields_csv
        .split(',')
        .map(|s| s.trim())
        .filter(|s| !s.is_empty())
        .collect();

    let max_items = if limit == 0 { arr.len() } else { limit };
    let mut results: Vec<&Value> = Vec::with_capacity(max_items.min(arr.len()));

    for item in arr {
        if results.len() >= max_items {
            break;
        }

        if trimmed_query.is_empty() {
            results.push(item);
            continue;
        }

        let matched = if fields.is_empty() {
            item.to_string().to_lowercase().contains(&trimmed_query)
        } else if let Some(obj) = item.as_object() {
            fields.iter().any(|field| {
                obj.get(*field)
                    .map(|val| match val {
                        Value::String(s) => s.to_lowercase().contains(&trimmed_query),
                        other => other.to_string().to_lowercase().contains(&trimmed_query),
                    })
                    .unwrap_or(false)
            })
        } else {
            false
        };

        if matched {
            results.push(item);
        }
    }

    serde_json::to_string(&results).unwrap_or_else(|_| "[]".to_string())
}
