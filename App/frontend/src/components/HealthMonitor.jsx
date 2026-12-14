import { useEffect, useState } from "react";
import { requestJson } from "../services/apiClient.js";

const intervalMs = 30000;
const mb = (bytes) => (bytes / 1048576).toFixed(1) + " MB";
const duration = (seconds) => {
  const days = Math.floor(seconds / 86400);
  const hours = Math.floor((seconds % 86400) / 3600);
  const mins = Math.floor((seconds % 3600) / 60);
  return `${days}d ${hours}h ${mins}m ${seconds % 60}s`;
};

export default function HealthMonitor({ refreshKey }) {
  const [data, setData] = useState(null);
  const [error, setError] = useState("");
  useEffect(() => {
    let active = true;
    let timer;
    async function poll() {
      try {
        const snapshot = await requestJson("/api/admin/system-health");
        if (active) { setData(snapshot); setError(""); }
      } catch (err) {
        if (active) { setData(null); setError(err.status === 401 || err.status === 403
          ? "Administrator sign-in is required." : "Monitoring API unavailable. Check Render and the database."); }
      } finally {
        if (active) timer = setTimeout(poll, intervalMs);
      }
    }
    poll();
    return () => { active = false; clearTimeout(timer); };
  }, [refreshKey]);

  const rows = data ? [
    ["Application", data.status],
    ["Database", data.database],
    ["Process uptime", duration(data.uptimeSeconds)],
    ["JVM heap", mb(data.heapUsedBytes) + (data.heapMaxBytes > 0 ? " / " + mb(data.heapMaxBytes) : "")],
    ["Process CPU", data.processCpuPercent == null ? "Unavailable" : data.processCpuPercent.toFixed(1) + "%"],
    ["Live JVM threads", data.liveThreads],
    ["Recorded HTTP requests", data.requests],
    ["HTTP 5xx responses", data.serverErrors],
    ["Mean response time", data.meanResponseMillis == null ? "No samples yet" : data.meanResponseMillis.toFixed(1) + " ms"],
  ] : [];
  return (
    <section className="admin-panel" aria-label="System health monitor">
      <h2>Live application health</h2>
      <p>Auto-refreshes every 30 seconds while this tab is open. Metrics are for the current application instance.</p>
      {error ? <p className="admin-alert admin-alert--error" role="alert">{error}</p>
        : !data ? <p className="admin-loading" role="status">Loading health metrics…</p>
        : <>
          <p role="status">Last checked: {new Date(data.checkedAt).toLocaleString()}</p>
          <div className="admin-table-wrap">
            <table className="admin-table">
              <thead><tr><th scope="col">Metric</th><th scope="col">Current value</th></tr></thead>
              <tbody>{rows.map(([label, value]) => (
                <tr key={label}><th scope="row">{label}</th><td>{value}</td></tr>
              ))}</tbody>
            </table>
          </div>
        </>}
      <p>Request totals and response times are since this instance started and may include health probes. Heap and process CPU are not host-wide usage. Render or an external uptime monitor is needed when the application is unreachable.</p>
    </section>
  );
}
