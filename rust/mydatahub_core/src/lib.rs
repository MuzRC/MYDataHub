mod cache;
mod geo;
mod rate_limiter;
mod search;

use jni::objects::{JByteArray, JClass, JString};
use jni::sys::{jbyteArray, jdouble, jint, jlong, jstring};
use jni::JNIEnv;
use serde::Serialize;

#[derive(Serialize)]
struct HealthStatus<'a> {
    engine: &'a str,
    version: &'a str,
    features: [&'a str; 4],
    status: &'a str,
}

fn jstring_to_rust(env: &mut JNIEnv, input: &JString) -> String {
    env.get_string(input)
        .map(|s| s.into())
        .unwrap_or_default()
}

fn rust_to_jstring(env: &mut JNIEnv, value: &str) -> jstring {
    env.new_string(value)
        .map(|s| s.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_muzrc_mydatahub_core_nativebridge_RustCore_nativeHealthCheck(
    mut env: JNIEnv,
    _class: JClass,
) -> jstring {
    let payload = HealthStatus {
        engine: "mydatahub_core",
        version: env!("CARGO_PKG_VERSION"),
        features: ["rate_limiter", "zlib_cache", "haversine_geo", "json_search"],
        status: "ok",
    };
    let json = serde_json::to_string(&payload)
        .unwrap_or_else(|_| r#"{"status":"ok"}"#.to_string());
    rust_to_jstring(&mut env, &json)
}

#[no_mangle]
pub extern "system" fn Java_com_muzrc_mydatahub_core_nativebridge_RustCore_nativeCheckRateLimit(
    mut env: JNIEnv,
    _class: JClass,
    bucket: JString,
    now_epoch_ms: jlong,
    max_per_minute: jint,
) -> jlong {
    let bucket_str = jstring_to_rust(&mut env, &bucket);
    let max_val = if max_per_minute < 0 { 0 } else { max_per_minute as usize };
    rate_limiter::check_and_record(&bucket_str, now_epoch_ms, max_val)
}

#[no_mangle]
pub extern "system" fn Java_com_muzrc_mydatahub_core_nativebridge_RustCore_nativeCompressCache(
    env: JNIEnv,
    _class: JClass,
    input: JByteArray,
) -> jbyteArray {
    let bytes = match env.convert_byte_array(&input) {
        Ok(b) => b,
        Err(_) => return std::ptr::null_mut(),
    };
    let compressed = match cache::compress_bytes(&bytes) {
        Ok(c) => c,
        Err(_) => return std::ptr::null_mut(),
    };
    env.byte_array_from_slice(&compressed)
        .map(|arr| arr.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_muzrc_mydatahub_core_nativebridge_RustCore_nativeDecompressCache(
    env: JNIEnv,
    _class: JClass,
    input: JByteArray,
) -> jbyteArray {
    let bytes = match env.convert_byte_array(&input) {
        Ok(b) => b,
        Err(_) => return std::ptr::null_mut(),
    };
    let decompressed = match cache::decompress_bytes(&bytes) {
        Ok(d) => d,
        Err(_) => return std::ptr::null_mut(),
    };
    env.byte_array_from_slice(&decompressed)
        .map(|arr| arr.into_raw())
        .unwrap_or(std::ptr::null_mut())
}

#[no_mangle]
pub extern "system" fn Java_com_muzrc_mydatahub_core_nativebridge_RustCore_nativeHaversineKm(
    _env: JNIEnv,
    _class: JClass,
    lat1: jdouble,
    lon1: jdouble,
    lat2: jdouble,
    lon2: jdouble,
) -> jdouble {
    geo::haversine_km(lat1, lon1, lat2, lon2)
}

#[no_mangle]
pub extern "system" fn Java_com_muzrc_mydatahub_core_nativebridge_RustCore_nativeFilterJsonArray(
    mut env: JNIEnv,
    _class: JClass,
    json_array: JString,
    query: JString,
    field_names_csv: JString,
    limit: jint,
) -> jstring {
    let json_str = jstring_to_rust(&mut env, &json_array);
    let query_str = jstring_to_rust(&mut env, &query);
    let fields_str = jstring_to_rust(&mut env, &field_names_csv);
    let max_limit = if limit < 0 { 0 } else { limit as usize };

    let filtered = search::filter_json_array(&json_str, &query_str, &fields_str, max_limit);
    rust_to_jstring(&mut env, &filtered)
}
