import { useEffect, useState } from "react";
import "./index.css";

const affirmations = [
  "All is Well.",
  "Stay Calm. Keep Smiling.",
  "Keep Going.",
  "I trust my abilities.",
  "I am good enough.",
  "I grow and improve every day.",
  "My potential is limitless.",
  "I am doing my best, and that is enough.",
  "I release fear and self-doubt.",
  "I handle uncertainty with ease.",
  "My thoughts are peaceful and calm.",
  "I let go of what no longer serves me.",
  "I am safe and grounded.",
  "I attract good opportunities.",
  "Things always work out for me.",
  "I am worthy of joy and success.",
  "I welcome abundance into my life.",
  "Today brings fresh possibilities.",
  "My body is strong, healthy, and energized.",
  "Every breath fills me with calm and vitality.",
  "I nourish my body and mind with care.",
  "I feel rested, balanced, and alive.",
  "Healing and strength flow through me.",
  "I attract kind, supportive, and genuine people.",
  "My relationships are built on trust and respect.",
  "I give and receive love effortlessly.",
  "I am surrounded by people who uplift me.",
  "I communicate with warmth and clarity.",
  "Opportunities flow naturally to my career.",
  "My hard work is recognized and rewarded.",
  "I bring value and confidence to everything I do.",
  "I am growing into the leader I want to be.",
  "Right doors open for me at the right time.",
  "Money flows to me easily and consistently.",
  "I am a magnet for financial abundance.",
  "I make smart, confident financial choices.",
  "Wealth and stability are my new normal.",
  "I am open to unexpected income and blessings.",
  "One step closer. Keep moving.",
  "Discipline today, freedom tomorrow.",
  "Don't stop until you're proud.",
  "Small progress is still progress.",
  "Focus on the next right action.",
  "I am stronger than my excuses.",
  "Hard days build stronger versions of me.",
  "Comfort zones don't build empires.",
  "Stay patient, stay hungry, stay consistent.",
  "Every effort counts—keep showing up.",
  "Action cures anxiety. Start now.",
  "I don't wish for it; I work for it.",
  "Future me is thanking me right now.",
  "Lock in. Make today count.",
  "Consistency beats intensity every time."
];

const read = (key, fallback) => {
  try {
    const value = localStorage.getItem(key);
    return value === null ? fallback : JSON.parse(value);
  } catch {
    return fallback;
  }
};

const save = (key, value) => localStorage.setItem(key, JSON.stringify(value));

function getNextSlot(start, end) {
  const now = new Date();
  const [sh, sm] = start.split(":").map(Number);
  const [eh, em] = end.split(":").map(Number);
  const startMinutes = sh * 60 + sm;
  const endMinutes = eh * 60 + em;
  const currentMinutes = now.getHours() * 60 + now.getMinutes();

  if (currentMinutes >= endMinutes) return null;

  const candidate = new Date(now);
  if (currentMinutes < startMinutes) {
    candidate.setHours(sh, sm, 0, 0);
  } else {
    candidate.setMinutes(Math.floor(now.getMinutes() / 30) * 30 + 30, 0, 0);
  }

  if (candidate.getHours() * 60 + candidate.getMinutes() >= endMinutes) return null;
  return candidate.getTime();
}

function formatTime(timestamp) {
  if (!timestamp) return "Not scheduled";
  return new Date(timestamp).toLocaleTimeString([], { hour: "numeric", minute: "2-digit" });
}

export default function App() {
  const [dark, setDark] = useState(() => read("affinesta-dark", false));
  const [affirmation, setAffirmation] = useState(() => read("affinesta-current", affirmations[0]));
  const [active, setActive] = useState(() => read("affinesta-active", false));
  const [start, setStart] = useState(() => read("affinesta-start", "08:00"));
  const [end, setEnd] = useState(() => read("affinesta-end", "22:00"));
  const [configured, setConfigured] = useState(() => read("affinesta-configured", false));
  const [pausedUntil, setPausedUntil] = useState(() => read("affinesta-pause", 0));
  const [nextAt, setNextAt] = useState(() => read("affinesta-next", 0));
  const [lastAt, setLastAt] = useState(() => read("affinesta-last", 0));
  const [showSettings, setShowSettings] = useState(false);
  const [customHours, setCustomHours] = useState("1");
  const [customMinutes, setCustomMinutes] = useState("0");
  const [message, setMessage] = useState("");
  const [clock, setClock] = useState(Date.now());

  useEffect(() => {
    document.documentElement.dataset.theme = dark ? "dark" : "light";
    save("affinesta-dark", dark);
  }, [dark]);

  useEffect(() => {
    save("affinesta-current", affirmation);
    save("affinesta-active", active);
    save("affinesta-start", start);
    save("affinesta-end", end);
    save("affinesta-configured", configured);
    save("affinesta-pause", pausedUntil);
    save("affinesta-next", nextAt);
    save("affinesta-last", lastAt);
  }, [affirmation, active, start, end, configured, pausedUntil, nextAt, lastAt]);

  function showNewAffirmation() {
    const today = new Date().toDateString();
    let used = read("affinesta-used", { date: today, indices: [] });
    if (used.date !== today || used.indices.length >= affirmations.length) {
      used = { date: today, indices: [] };
    }

    const available = affirmations.map((_, i) => i).filter(i => !used.indices.includes(i));
    const selected = available[Math.floor(Math.random() * available.length)];
    used.indices.push(selected);
    save("affinesta-used", used);
    setAffirmation(affirmations[selected]);
  }

  function startReminders() {
    if (!configured) {
      setShowSettings(true);
      setMessage("Choose your daily reminder hours to get started.");
      return;
    }
    setPausedUntil(0);
    setActive(true);
    setNextAt(getNextSlot(start, end) || 0);
    setMessage("Your reminders are active while this website remains open.");
    if ("Notification" in window && Notification.permission === "default") {
      Notification.requestPermission();
    }
  }

  function stopReminders() {
    setActive(false);
    setNextAt(0);
    setMessage("Reminders stopped.");
  }

  function pauseFor(milliseconds) {
    const until = Date.now() + milliseconds;
    setPausedUntil(until);
    setNextAt(0);
    setMessage(`Reminders paused until ${formatTime(until)}.`);
  }

  function pauseForDay() {
    const tomorrow = new Date();
    tomorrow.setDate(tomorrow.getDate() + 1);
    tomorrow.setHours(7, 0, 0, 0);
    pauseFor(tomorrow.getTime() - Date.now());
  }

  function resumeNow() {
    setPausedUntil(0);
    if (active) setNextAt(getNextSlot(start, end) || 0);
    setMessage("Reminders resumed.");
  }

  function saveSettings() {
    if (end <= start) {
      setMessage("End time must be later than start time.");
      return;
    }
    setConfigured(true);
    setShowSettings(false);
    if (active) setNextAt(getNextSlot(start, end) || 0);
    setMessage("Your daily reminder hours have been saved.");
  }

  function startCustomPause() {
    const minutes = Number(customHours) * 60 + Number(customMinutes);
    if (minutes < 1) {
      setMessage("Choose a pause duration of at least one minute.");
      return;
    }
    pauseFor(minutes * 60000);
  }

  useEffect(() => {
    const timer = setInterval(() => {
      const now = Date.now();
      setClock(now);

      if (pausedUntil && now >= pausedUntil) {
        setPausedUntil(0);
        if (active) setNextAt(getNextSlot(start, end) || 0);
        setMessage("Your pause has ended.");
      }

      if (active && !pausedUntil && nextAt && now >= nextAt) {
        const [sh, sm] = start.split(":").map(Number);
        const [eh, em] = end.split(":").map(Number);
        const mins = new Date().getHours() * 60 + new Date().getMinutes();
        if (mins >= sh * 60 + sm && mins < eh * 60 + em) {
          showNewAffirmation();
          setLastAt(now);
          if ("Notification" in window && Notification.permission === "granted") {
            new Notification("Affinesta", { body: affirmation });
          }
          setNextAt(getNextSlot(start, end) || 0);
        } else {
          setNextAt(0);
        }
      }
    }, 1000);

    return () => clearInterval(timer);
  }, [active, pausedUntil, nextAt, start, end, affirmation]);

  const isPaused = pausedUntil > clock;
  const remaining = nextAt > clock ? nextAt - clock : 0;
  const countdown = remaining > 0
    ? `${Math.floor(remaining / 3600000)}h ${Math.floor((remaining % 3600000) / 60000)}m ${Math.floor((remaining % 60000) / 1000)}s`
    : "—";

  return (
    <main className="app-shell">
      <header className="topbar">
        <a className="brand" href="#" aria-label="Affinesta home">
          <span className="brand-mark">✦</span>
          <span>AFFINESTA</span>
        </a>
        <div className="top-actions">
          <button className="icon-button" onClick={() => setDark(!dark)} title="Toggle theme">
            {dark ? "☀" : "☾"}
          </button>
          <button className="settings-button" onClick={() => setShowSettings(!showSettings)}>
            ⚙ <span>Settings</span>
          </button>
        </div>
      </header>

      <section className="hero">
        <div className="eyebrow">A LITTLE SPACE FOR A BETTER YOU</div>
        <h1>Make room for<br /><span>positive thoughts.</span></h1>
        <p>Affirm your thoughts. Manifest your growth.</p>
      </section>

      <section className="affirmation-card">
        <div className="card-label">✧ &nbsp; A MOMENT FOR YOU</div>
        <blockquote>{affirmation}</blockquote>
        <div className="card-star">✦</div>
        <div className="card-bottom">YOUR DAILY MOMENT OF POSITIVITY</div>
      </section>

      <div className="main-actions">
        <button className="primary-button" onClick={showNewAffirmation}>✦ &nbsp; New Affirmation</button>
        <button className="secondary-button" onClick={() => setShowSettings(!showSettings)}>⚙ &nbsp; Reminder Settings</button>
      </div>

      <section className="status-panel">
        <div className="status-heading">
          <div>
            <div className="section-kicker">YOUR ROUTINE</div>
            <h2>Reminder status</h2>
          </div>
          <span className={`status-pill ${active && !isPaused ? "on" : "off"}`}>
            <i /> {isPaused ? "Paused" : active ? "Active" : "Stopped"}
          </span>
        </div>
        <div className="status-grid">
          <div><span>DAILY WINDOW</span><strong>{configured ? `${start} – ${end}` : "Not configured"}</strong></div>
          <div><span>FREQUENCY</span><strong>Every 30 minutes</strong></div>
          <div><span>LAST AFFIRMATION</span><strong>{lastAt ? formatTime(lastAt) : "Not yet sent"}</strong></div>
          <div><span>NEXT REMINDER</span><strong>{active && !isPaused ? formatTime(nextAt) : "Not scheduled"}</strong></div>
        </div>
        {active && !isPaused && nextAt > 0 && <div className="countdown">Next reminder in <strong>{countdown}</strong></div>}
        {isPaused && <div className="countdown">Pause ends at <strong>{formatTime(pausedUntil)}</strong></div>}
        <div className="status-actions">
          <button className="primary-button small" onClick={active ? stopReminders : startReminders}>
            {active ? "Stop Reminders" : "Start Reminders"}
          </button>
          <button className="text-button" onClick={() => setShowSettings(true)}>Manage preferences →</button>
        </div>
        <p className="notice">Browser reminders work while this page is open. Background delivery is not guaranteed.</p>
      </section>

      {showSettings && (
        <section className="settings-panel">
          <div className="panel-heading">
            <div><div className="section-kicker">MAKE IT YOURS</div><h2>Reminder settings</h2></div>
            <button className="close-button" onClick={() => setShowSettings(false)}>×</button>
          </div>

          <div className="setting-block">
            <h3>Daily reminder hours</h3>
            <p>Choose when you'd like to receive positive reminders.</p>
            <div className="time-fields">
              <label>Start time<input type="time" value={start} onChange={e => setStart(e.target.value)} /></label>
              <label>End time<input type="time" value={end} onChange={e => setEnd(e.target.value)} /></label>
            </div>
            <button className="primary-button small full" onClick={saveSettings}>Save reminder hours</button>
          </div>

          <div className="setting-block">
            <h3>Pause options</h3>
            <div className="pause-options">
              <button onClick={pauseForDay}><span>☀</span><span><strong>For the day</strong><small>Pause until 7:00 AM tomorrow</small></span><b>→</b></button>
              <button onClick={() => pauseFor(2 * 60 * 60 * 1000)}><span>◷</span><span><strong>For 2 hours</strong><small>Automatically resume afterwards</small></span><b>→</b></button>
            </div>
            <div className="custom-pause">
              <h3>Pause for a while</h3>
              <div className="duration-fields">
                <label>Hours<input type="number" min="0" max="23" value={customHours} onChange={e => setCustomHours(e.target.value)} /></label>
                <label>Minutes<input type="number" min="0" max="59" value={customMinutes} onChange={e => setCustomMinutes(e.target.value)} /></label>
                <button className="secondary-button" onClick={startCustomPause}>Pause</button>
              </div>
            </div>
            <button className="resume-button" onClick={resumeNow}>▶ &nbsp; Resume now</button>
          </div>
        </section>
      )}

      {message && <div className="toast" role="status">{message}<button onClick={() => setMessage("")}>×</button></div>}

      <footer>
        <div className="footer-brand">AFFINESTA <span>✦</span></div>
        <p>Small reminders. A brighter you.</p>
        <small>Affirm your thoughts. Manifest your growth.</small>
        <div className="footer-note">An interactive web experience · Made with intention 💜</div>
      </footer>
    </main>
  );
}
