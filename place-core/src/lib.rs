// PlaceMusic native core — JNI bridge.
// Ported from heast-music backend (GPL-3.0), adapted for PlaceMusic.
// JNI symbols match: com.dapskikir.placemusic.data.native.PlaceNativeCore
pub mod innertube;
pub mod lyra;
pub mod recommendation;
pub mod sanitizer;
pub mod translator;

use jni::objects::{JClass, JString};
use jni::sys::jstring;
use jni::JNIEnv;

fn clear_pending_exception(env: &mut JNIEnv) {
    if env.exception_check().unwrap_or(false) {
        let _ = env.exception_clear();
    }
}

fn to_jstring(env: &mut JNIEnv, s: &str) -> jstring {
    clear_pending_exception(env);
    match env.new_string(s) {
        Ok(js) => js.into_raw(),
        Err(_) => {
            clear_pending_exception(env);
            match env.new_string("") {
                Ok(empty) => empty.into_raw(),
                Err(_) => std::ptr::null_mut(),
            }
        }
    }
}

fn get_string(env: &mut JNIEnv, input: &JString, default: &str) -> String {
    match env.get_string(input) {
        Ok(s) => s.into(),
        Err(_) => default.to_string(),
    }
}

#[no_mangle]
pub extern "system" fn Java_com_dapskikir_placemusic_data_native_PlaceNativeCore_cleanTrackTitle(
    mut env: JNIEnv,
    _class: JClass,
    raw_title: JString,
) -> jstring {
    let input = get_string(&mut env, &raw_title, "");
    let cleaned = sanitizer::clean_title(&input);
    to_jstring(&mut env, &cleaned)
}

#[no_mangle]
pub extern "system" fn Java_com_dapskikir_placemusic_data_native_PlaceNativeCore_rankCandidates(
    mut env: JNIEnv,
    _class: JClass,
    candidates_json: JString,
    profile_json: JString,
) -> jstring {
    let cand_str = get_string(&mut env, &candidates_json, "[]");
    let prof_str = get_string(&mut env, &profile_json, "[]");

    let candidates: Vec<recommendation::CandidateTrack> = match serde_json::from_str(&cand_str) {
        Ok(c) => c,
        Err(_) => return to_jstring(&mut env, &cand_str),
    };
    let profile: recommendation::TasteProfile = match serde_json::from_str(&prof_str) {
        Ok(p) => p,
        Err(_) => return to_jstring(&mut env, &cand_str),
    };

    let ranked = recommendation::rank_candidates(candidates, &profile);
    let output = serde_json::to_string(&ranked).unwrap_or_else(|_| "[]".to_string());
    to_jstring(&mut env, &output)
}

#[no_mangle]
pub extern "system" fn Java_com_dapskikir_placemusic_data_native_PlaceNativeCore_parseAutomixTracks(
    mut env: JNIEnv,
    _class: JClass,
    raw_json: JString,
    current_video_id: JString,
) -> jstring {
    let json_str = get_string(&mut env, &raw_json, "[]");
    let video_id_str = get_string(&mut env, &current_video_id, "");
    let tracks = innertube::parse_automix_radio(&json_str, &video_id_str);
    let output = serde_json::to_string(&tracks).unwrap_or_else(|_| "[]".to_string());
    to_jstring(&mut env, &output)
}

#[no_mangle]
pub extern "system" fn Java_com_dapskikir_placemusic_data_native_PlaceNativeCore_buildDeepLPayload(
    mut env: JNIEnv,
    _class: JClass,
    lines_json: JString,
    target_lang: JString,
) -> jstring {
    let lines_str = get_string(&mut env, &lines_json, "");
    let lang_str = get_string(&mut env, &target_lang, "id");

    let lines: Vec<String> = match serde_json::from_str(&lines_str) {
        Ok(l) => l,
        Err(_) => Vec::new(),
    };

    let payload = translator::build_payload(&lines, &lang_str);
    to_jstring(&mut env, &payload)
}

#[no_mangle]
pub extern "system" fn Java_com_dapskikir_placemusic_data_native_PlaceNativeCore_parseDeepLTranslations(
    mut env: JNIEnv,
    _class: JClass,
    response_json: JString,
) -> jstring {
    let resp_str = get_string(&mut env, &response_json, "[]");
    let translations = translator::parse_response(&resp_str);
    let output = serde_json::to_string(&translations).unwrap_or_else(|_| "[]".to_string());
    to_jstring(&mut env, &output)
}

#[no_mangle]
pub extern "system" fn Java_com_dapskikir_placemusic_data_native_PlaceNativeCore_parseLyraLyrics(
    mut env: JNIEnv,
    _class: JClass,
    raw_json: JString,
    duration_ms: jni::sys::jlong,
) -> jstring {
    let json_str = get_string(&mut env, &raw_json, "");
    let output = match lyra::parse_lyra_response(&json_str, duration_ms) {
        Some(sel) => {
            let lines = json_lines(&sel);
            serde_json::to_string(&lines).unwrap_or_default()
        }
        None => String::new(),
    };
    to_jstring(&mut env, &output)
}

#[no_mangle]
pub extern "system" fn Java_com_dapskikir_placemusic_data_native_PlaceNativeCore_parseAutomixTracksPacked(
    mut env: JNIEnv,
    _class: JClass,
    raw_json: JString,
    current_video_id: JString,
) -> jstring {
    let json_str = get_string(&mut env, &raw_json, "");
    let video_id_str = get_string(&mut env, &current_video_id, "");
    let tracks = innertube::parse_automix_radio(&json_str, &video_id_str);
    let packed = innertube::pack_tracks(&tracks);
    to_jstring(&mut env, &packed)
}

#[no_mangle]
pub extern "system" fn Java_com_dapskikir_placemusic_data_native_PlaceNativeCore_parseYtmSearchPacked(
    mut env: JNIEnv,
    _class: JClass,
    raw_json: JString,
) -> jstring {
    let json_str = get_string(&mut env, &raw_json, "");
    let tracks = innertube::parse_ytm_search(&json_str);
    let packed = innertube::pack_tracks(&tracks);
    to_jstring(&mut env, &packed)
}

#[no_mangle]
pub extern "system" fn Java_com_dapskikir_placemusic_data_native_PlaceNativeCore_parseLyraLyricsPacked(
    mut env: JNIEnv,
    _class: JClass,
    raw_json: JString,
    duration_ms: jni::sys::jlong,
) -> jstring {
    let json_str = get_string(&mut env, &raw_json, "");
    let output = match lyra::parse_lyra_response(&json_str, duration_ms) {
        Some(sel) => lyra::pack_lyrics(&sel),
        None => String::new(),
    };
    to_jstring(&mut env, &output)
}

fn json_lines(sel: &lyra::LyricSelection) -> serde_json::Value {
    serde_json::json!({
        "provider": sel.provider,
        "is_synced": sel.is_synced,
        "lines": sel.lines,
    })
}
