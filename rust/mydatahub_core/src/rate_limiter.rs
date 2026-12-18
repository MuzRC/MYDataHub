use std::collections::{HashMap, VecDeque};
use std::sync::{Mutex, OnceLock};

const WINDOW_MS: i64 = 60_000;

static LIMITER_STATE: OnceLock<Mutex<HashMap<String, VecDeque<i64>>>> = OnceLock::new();

fn state() -> &'static Mutex<HashMap<String, VecDeque<i64>>> {
    LIMITER_STATE.get_or_init(|| Mutex::new(HashMap::new()))
}

/// Checks sliding-window rate limit for a bucket (e.g., "weather", "data-catalogue", "opendosm").
/// Returns 0 if allowed (and records timestamp), or remaining milliseconds to wait if throttled.
pub fn check_and_record(bucket: &str, now_ms: i64, max_per_minute: usize) -> i64 {
    if max_per_minute == 0 {
        return 0;
    }

    let mut guard = match state().lock() {
        Ok(g) => g,
        Err(poisoned) => poisoned.into_inner(),
    };

    let queue = guard.entry(bucket.to_string()).or_default();

    while let Some(&oldest) = queue.front() {
        if now_ms - oldest >= WINDOW_MS {
            queue.pop_front();
        } else {
            break;
        }
    }

    if queue.len() < max_per_minute {
        queue.push_back(now_ms);
        0
    } else if let Some(&oldest) = queue.front() {
        let wait = WINDOW_MS - (now_ms - oldest);
        wait.max(1)
    } else {
        1_000
    }
}
