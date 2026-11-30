#![cfg_attr(not(debug_assertions), windows_subsystem = "windows")]
use rdev::{listen, EventType, Key};
use serde::Serialize;
use std::{sync::atomic::{AtomicBool, Ordering}, thread, time::{Duration, Instant}};
use tauri::{menu::{Menu, MenuItem}, tray::TrayIconBuilder, AppHandle, Emitter, LogicalSize, Manager, WindowEvent};

struct Locked(AtomicBool);
#[derive(Serialize, Clone)] struct KeyEv { key: String, right: bool }
#[derive(Serialize, Clone)] struct MouseEv { nx: f64, ny: f64 }

fn is_right(k: &Key) -> bool {
    matches!(k, Key::KeyY|Key::KeyU|Key::KeyI|Key::KeyO|Key::KeyP|Key::KeyH|Key::KeyJ|Key::KeyK|Key::KeyL
        |Key::KeyN|Key::KeyM|Key::Return|Key::Backspace|Key::Num6|Key::Num7|Key::Num8|Key::Num9|Key::Num0
        |Key::SemiColon|Key::Quote)
}
fn cat(app: &AppHandle) -> Option<tauri::WebviewWindow> { app.get_webview_window("main") }
fn apply_lock(app: &AppHandle, v: bool) {
    app.state::<Locked>().0.store(v, Ordering::Relaxed);
    if let Some(w) = cat(app) { let _ = w.set_ignore_cursor_events(v); }
    let _ = app.emit("lock", v);
}
fn show_settings(app: &AppHandle) {
    if let Some(w) = app.get_webview_window("settings") { let _ = w.show(); let _ = w.unminimize(); let _ = w.set_focus(); }
}
#[tauri::command] fn drag_cat(app: AppHandle) { if let Some(w) = cat(&app) { let _ = w.start_dragging(); } }
#[tauri::command] fn set_size(app: AppHandle, size: f64) { if let Some(w) = cat(&app) { let _ = w.set_size(LogicalSize::new(size, size)); } }
#[tauri::command] fn set_lock(app: AppHandle, v: bool) { apply_lock(&app, v); }
#[tauri::command] fn show_cat(app: AppHandle, v: bool) { if let Some(w) = cat(&app) { let _ = if v { w.show() } else { w.hide() }; } }
#[tauri::command] fn center_cat(app: AppHandle) { if let Some(w) = cat(&app) { let _ = w.center(); } }
#[tauri::command] fn open_settings(app: AppHandle) { show_settings(&app); }
#[tauri::command] fn quit_app(app: AppHandle) { app.exit(0); }

fn main() {
    tauri::Builder::default()
        .manage(Locked(AtomicBool::new(false)))
        .invoke_handler(tauri::generate_handler![drag_cat, set_size, set_lock, show_cat, center_cat, open_settings, quit_app])
        .on_window_event(|window, event| {
            // Bấm X ở cài đặt: chỉ thu nhỏ xuống thanh tác vụ, mèo vẫn ở yên
            if let WindowEvent::CloseRequested { api, .. } = event {
                if window.label() == "settings" { api.prevent_close(); let _ = window.minimize(); }
            }
        })
        .setup(|app| {
            let m1 = MenuItem::with_id(app, "settings", "Mở cài đặt", true, None::<&str>)?;
            let m2 = MenuItem::with_id(app, "lock", "Khóa / Mở khóa mèo", true, None::<&str>)?;
            let m3 = MenuItem::with_id(app, "quit", "Thoát hoàn toàn", true, None::<&str>)?;
            let menu = Menu::with_items(app, &[&m1, &m2, &m3])?;
            TrayIconBuilder::new()
                .icon(app.default_window_icon().unwrap().clone())
                .menu(&menu)
                .on_menu_event(|app, ev| match ev.id.as_ref() {
                    "quit" => app.exit(0),
                    "settings" => show_settings(app),
                    "lock" => { let v = !app.state::<Locked>().0.load(Ordering::Relaxed); apply_lock(app, v); }
                    _ => {}
                })
                .build(app)?;

            // Chỉ để chạy animation: không lưu, không gửi mạng.
            let h = app.handle().clone();
            thread::spawn(move || {
                let mut last = Instant::now();
                let _ = listen(move |ev| match ev.event_type {
                    EventType::KeyPress(k) => {
                        let s = format!("{:?}", k);
                        let key = s.trim_start_matches("Key").trim_start_matches("Num").to_string();
                        let _ = h.emit("key", KeyEv { key, right: is_right(&k) });
                    }
                    EventType::ButtonPress(_) => { let _ = h.emit("click", ()); }
                    EventType::MouseMove { x, y } => {
                        if last.elapsed() < Duration::from_millis(16) { return; }
                        last = Instant::now();
                        if let Some(w) = h.get_webview_window("main") {
                            if let (Ok(p), Ok(s)) = (w.outer_position(), w.outer_size()) {
                                let _ = h.emit("mouse", MouseEv { nx: (x - p.x as f64) / s.width as f64, ny: (y - p.y as f64) / s.height as f64 });
                            }
                        }
                    }
                    _ => {}
                });
            });
            Ok(())
        })
        .run(tauri::generate_context!())
        .expect("loi chay app");
}
