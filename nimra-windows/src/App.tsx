import { useState } from "react";
import { invoke } from "@tauri-apps/api/core";

const dashboardUrl = "https://nimra-ai-097657.v2.appdeploy.ai/";
const apps = [
  { id: "notepad", name: "Notepad", icon: "📝", detail: "Text editor" },
  { id: "calculator", name: "Calculator", icon: "🧮", detail: "Quick calculations" },
  { id: "paint", name: "Paint", icon: "🎨", detail: "Drawing app" },
  { id: "explorer", name: "File Explorer", icon: "📁", detail: "Browse your files" }
];

export default function App() {
  const [status, setStatus] = useState("Nimra ready. Choose an action.");
  const [busy, setBusy] = useState(false);

  async function launch(id: string) {
    setBusy(true);
    setStatus("Opening " + id + "...");
    try {
      const message = await invoke<string>("open_app", { app: id });
      setStatus(message);
    } catch (error) {
      setStatus("Could not open app: " + String(error));
    } finally {
      setBusy(false);
    }
  }

  return <main className="shell">
    <header className="topbar">
      <div className="brand"><div className="orb">N</div><div><strong>NIMRA</strong><small>DESKTOP ASSISTANT</small></div></div>
      <span className="online"><i /> Desktop mode</span>
    </header>
    <section className="hero">
      <p className="eyebrow">YOUR PERSONAL AI ASSISTANT</p>
      <h1>Assalam-o-Alaikum!</h1>
      <p className="sub">Main Nimra hoon. Aapka computer assistant.</p>
      <div className="status"><span className="pulse" />{status}</div>
    </section>
    <section className="section">
      <div className="section-head"><div><p className="eyebrow">QUICK ACTIONS</p><h2>Computer apps</h2></div><span className="muted">Safe launch list</span></div>
      <div className="apps">{apps.map(app => <button className="app" key={app.id} disabled={busy} onClick={() => launch(app.id)}>
        <span className="app-icon">{app.icon}</span><span className="app-name">{app.name}</span><span className="app-detail">{app.detail}</span>
      </button>)}</div>
    </section>
    <section className="dashboard">
      <div><p className="eyebrow">WEB DASHBOARD</p><h2>Continue with Nimra AI</h2><p className="muted">Open your existing Nimra web dashboard in your browser.</p></div>
      <button className="primary" onClick={() => window.open(dashboardUrl, "_blank", "noopener,noreferrer")}>Open dashboard ↗</button>
    </section>
    <footer>Version 0.1.0 · Local desktop starter · Sensitive actions are not enabled</footer>
  </main>;
}