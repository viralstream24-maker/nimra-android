#[tauri::command]
fn open_app(app: String) -> Result<String, String> {
    #[cfg(target_os = "windows")]
    {
        let (program, args): (&str, &[&str]) = match app.as_str() {
            "notepad" => ("notepad.exe", &[]),
            "calculator" => ("calc.exe", &[]),
            "paint" => ("mspaint.exe", &[]),
            "explorer" => ("explorer.exe", &[]),
            _ => return Err("This app is not in Nimra's approved launch list.".into()),
        };

        std::process::Command::new(program)
            .args(args)
            .spawn()
            .map(|_| format!("{} launch request sent to Windows.", app))
            .map_err(|e| format!("Windows could not start {}: {}", app, e))
    }
    #[cfg(not(target_os = "windows"))]
    {
        let _ = app;
        Err("Nimra desktop app launcher is currently configured for Windows only.".into())
    }
}

#[cfg_attr(mobile, tauri::mobile_entry_point)]
pub fn run() {
    tauri::Builder::default()
        .invoke_handler(tauri::generate_handler![open_app])
        .run(tauri::generate_context!())
        .expect("error while running Nimra Desktop");
}
