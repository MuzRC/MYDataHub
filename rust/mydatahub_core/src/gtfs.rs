use crate::geo;
use serde::Serialize;

#[derive(Serialize, Default)]
pub struct GtfsVehicle {
    pub entity_id: String,
    pub vehicle_id: String,
    pub label: String,
    pub license_plate: String,
    pub route_id: String,
    pub trip_id: String,
    pub latitude: f64,
    pub longitude: f64,
    pub bearing: f32,
    pub speed_kmh: f32,
    pub timestamp: u64,
    pub status: String,
    pub stop_id: String,
    pub distance_km: f64,
}

#[derive(Serialize)]
pub struct GtfsDecodeResponse {
    pub ok: bool,
    pub error: String,
    pub feed_timestamp: u64,
    pub total_vehicles: usize,
    pub vehicles: Vec<GtfsVehicle>,
}

struct WireReader<'a> {
    data: &'a [u8],
    pos: usize,
}

impl<'a> WireReader<'a> {
    fn new(data: &'a [u8]) -> Self {
        Self { data, pos: 0 }
    }

    fn is_eof(&self) -> bool {
        self.pos >= self.data.len()
    }

    fn read_varint(&mut self) -> Option<u64> {
        let mut result: u64 = 0;
        let mut shift: u32 = 0;
        while self.pos < self.data.len() && shift < 64 {
            let b = self.data[self.pos];
            self.pos += 1;
            result |= ((b & 0x7F) as u64) << shift;
            if (b & 0x80) == 0 {
                return Some(result);
            }
            shift += 7;
        }
        None
    }

    fn read_tag(&mut self) -> Option<(u32, u8)> {
        let v = self.read_varint()?;
        let field_num = (v >> 3) as u32;
        let wire_type = (v & 0x07) as u8;
        Some((field_num, wire_type))
    }

    fn read_bytes(&mut self) -> Option<&'a [u8]> {
        let len = self.read_varint()? as usize;
        if self.pos.checked_add(len)? > self.data.len() {
            return None;
        }
        let slice = &self.data[self.pos..self.pos + len];
        self.pos += len;
        Some(slice)
    }

    fn read_string(&mut self) -> Option<String> {
        let bytes = self.read_bytes()?;
        Some(String::from_utf8_lossy(bytes).trim().to_string())
    }

    fn read_f32(&mut self) -> Option<f32> {
        if self.pos.checked_add(4)? > self.data.len() {
            return None;
        }
        let arr: [u8; 4] = self.data[self.pos..self.pos + 4].try_into().ok()?;
        self.pos += 4;
        Some(f32::from_le_bytes(arr))
    }

    fn skip_field(&mut self, wire_type: u8) -> Option<()> {
        match wire_type {
            0 => {
                self.read_varint()?;
                Some(())
            }
            1 => {
                if self.pos.checked_add(8)? > self.data.len() {
                    return None;
                }
                self.pos += 8;
                Some(())
            }
            2 => {
                self.read_bytes()?;
                Some(())
            }
            5 => {
                if self.pos.checked_add(4)? > self.data.len() {
                    return None;
                }
                self.pos += 4;
                Some(())
            }
            _ => None,
        }
    }
}

fn parse_header_timestamp(bytes: &[u8]) -> u64 {
    let mut r = WireReader::new(bytes);
    let mut ts: u64 = 0;
    while !r.is_eof() {
        let (field, wt) = match r.read_tag() {
            Some(t) => t,
            None => break,
        };
        if field == 3 && wt == 0 {
            ts = r.read_varint().unwrap_or(0);
        } else if r.skip_field(wt).is_none() {
            break;
        }
    }
    ts
}

fn parse_trip(bytes: &[u8], out: &mut GtfsVehicle) {
    let mut r = WireReader::new(bytes);
    while !r.is_eof() {
        let (field, wt) = match r.read_tag() {
            Some(t) => t,
            None => break,
        };
        match (field, wt) {
            (1, 2) => out.trip_id = r.read_string().unwrap_or_default(),
            (5, 2) => out.route_id = r.read_string().unwrap_or_default(),
            _ => {
                if r.skip_field(wt).is_none() {
                    break;
                }
            }
        }
    }
}

fn parse_position(bytes: &[u8], out: &mut GtfsVehicle) -> bool {
    let mut r = WireReader::new(bytes);
    let mut has_lat = false;
    let mut has_lon = false;
    while !r.is_eof() {
        let (field, wt) = match r.read_tag() {
            Some(t) => t,
            None => break,
        };
        match (field, wt) {
            (1, 5) => {
                if let Some(lat) = r.read_f32() {
                    if lat.is_finite() {
                        out.latitude = lat as f64;
                        has_lat = true;
                    }
                }
            }
            (2, 5) => {
                if let Some(lon) = r.read_f32() {
                    if lon.is_finite() {
                        out.longitude = lon as f64;
                        has_lon = true;
                    }
                }
            }
            (3, 5) => {
                if let Some(b) = r.read_f32() {
                    if b.is_finite() {
                        out.bearing = b;
                    }
                }
            }
            (5, 5) => {
                if let Some(mps) = r.read_f32() {
                    if mps.is_finite() && mps >= 0.0 {
                        // GTFS-RT speed is in meters/second -> convert to km/h
                        out.speed_kmh = (mps * 3.6 * 10.0).round() / 10.0;
                    }
                }
            }
            _ => {
                if r.skip_field(wt).is_none() {
                    break;
                }
            }
        }
    }
    has_lat && has_lon && (out.latitude.abs() > 0.01 || out.longitude.abs() > 0.01)
}

fn parse_vehicle_descriptor(bytes: &[u8], out: &mut GtfsVehicle) {
    let mut r = WireReader::new(bytes);
    while !r.is_eof() {
        let (field, wt) = match r.read_tag() {
            Some(t) => t,
            None => break,
        };
        match (field, wt) {
            (1, 2) => out.vehicle_id = r.read_string().unwrap_or_default(),
            (2, 2) => out.label = r.read_string().unwrap_or_default(),
            (3, 2) => out.license_plate = r.read_string().unwrap_or_default(),
            _ => {
                if r.skip_field(wt).is_none() {
                    break;
                }
            }
        }
    }
}

fn parse_vehicle_position(bytes: &[u8], entity_id: String, user_lat: f64, user_lon: f64) -> Option<GtfsVehicle> {
    let mut r = WireReader::new(bytes);
    let mut v = GtfsVehicle {
        entity_id,
        status: "IN_TRANSIT".to_string(),
        ..Default::default()
    };
    let mut has_pos = false;

    while !r.is_eof() {
        let (field, wt) = match r.read_tag() {
            Some(t) => t,
            None => break,
        };
        match (field, wt) {
            (1, 2) => {
                if let Some(b) = r.read_bytes() {
                    parse_trip(b, &mut v);
                }
            }
            (2, 2) => {
                if let Some(b) = r.read_bytes() {
                    if parse_position(b, &mut v) {
                        has_pos = true;
                    }
                }
            }
            (4, 0) => {
                let code = r.read_varint().unwrap_or(2);
                v.status = match code {
                    0 => "INCOMING".to_string(),
                    1 => "STOPPED".to_string(),
                    _ => "IN_TRANSIT".to_string(),
                };
            }
            (5, 0) => {
                v.timestamp = r.read_varint().unwrap_or(0);
            }
            (7, 2) => {
                v.stop_id = r.read_string().unwrap_or_default();
            }
            (8, 2) => {
                if let Some(b) = r.read_bytes() {
                    parse_vehicle_descriptor(b, &mut v);
                }
            }
            _ => {
                if r.skip_field(wt).is_none() {
                    break;
                }
            }
        }
    }

    if !has_pos {
        return None;
    }

    if v.vehicle_id.is_empty() {
        v.vehicle_id = v.entity_id.clone();
    }
    if v.label.is_empty() {
        v.label = if !v.license_plate.is_empty() {
            v.license_plate.clone()
        } else {
            v.vehicle_id.clone()
        };
    }

    if user_lat.is_finite() && user_lon.is_finite() && (user_lat.abs() > 0.01 || user_lon.abs() > 0.01) {
        let d = geo::haversine_km(user_lat, user_lon, v.latitude, v.longitude);
        v.distance_km = (d * 10.0).round() / 10.0;
    }

    Some(v)
}

fn parse_entity(bytes: &[u8], user_lat: f64, user_lon: f64) -> Option<GtfsVehicle> {
    let mut r = WireReader::new(bytes);
    let mut entity_id = String::new();
    let mut vp_slice: Option<&[u8]> = None;

    while !r.is_eof() {
        let (field, wt) = match r.read_tag() {
            Some(t) => t,
            None => break,
        };
        match (field, wt) {
            (1, 2) => entity_id = r.read_string().unwrap_or_default(),
            (4, 2) => vp_slice = r.read_bytes(),
            _ => {
                if r.skip_field(wt).is_none() {
                    break;
                }
            }
        }
    }

    let vp = vp_slice?;
    parse_vehicle_position(vp, entity_id, user_lat, user_lon)
}

/// Decodes GTFS-Realtime binary Protobuf payload into structured JSON with Haversine distance.
pub fn decode_gtfs_vehicle_positions(pb_bytes: &[u8], user_lat: f64, user_lon: f64) -> String {
    if pb_bytes.is_empty() {
        let resp = GtfsDecodeResponse {
            ok: false,
            error: "Empty GTFS protobuf payload".to_string(),
            feed_timestamp: 0,
            total_vehicles: 0,
            vehicles: Vec::new(),
        };
        return serde_json::to_string(&resp).unwrap_or_else(|_| r#"{"ok":false}"#.to_string());
    }

    let mut r = WireReader::new(pb_bytes);
    let mut feed_ts: u64 = 0;
    let mut vehicles: Vec<GtfsVehicle> = Vec::new();

    while !r.is_eof() {
        let (field, wt) = match r.read_tag() {
            Some(t) => t,
            None => break,
        };
        match (field, wt) {
            (1, 2) => {
                if let Some(hdr) = r.read_bytes() {
                    feed_ts = parse_header_timestamp(hdr);
                }
            }
            (2, 2) => {
                if let Some(ent) = r.read_bytes() {
                    if let Some(v) = parse_entity(ent, user_lat, user_lon) {
                        vehicles.push(v);
                    }
                }
            }
            _ => {
                if r.skip_field(wt).is_none() {
                    break;
                }
            }
        }
    }

    // Sort by route_id then nearest distance
    vehicles.sort_by(|a, b| {
        a.distance_km
            .partial_cmp(&b.distance_km)
            .unwrap_or(std::cmp::Ordering::Equal)
            .then_with(|| a.route_id.cmp(&b.route_id))
    });

    let total = vehicles.len();
    let resp = GtfsDecodeResponse {
        ok: true,
        error: String::new(),
        feed_timestamp: feed_ts,
        total_vehicles: total,
        vehicles,
    };

    serde_json::to_string(&resp).unwrap_or_else(|_| r#"{"ok":false,"error":"serialize"}"#.to_string())
}
