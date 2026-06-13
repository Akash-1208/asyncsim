import { RefreshCw, Square } from 'lucide-react';
import { cancelRun, getRun, listRuns } from '../api/asyncsimApi.js';
import { useCallback, useEffect, useState } from 'react';
import { useRunsSocket } from '../hooks/useRunsSocket.js';

export default function SimulationMonitor() {
  const [runs, setRuns] = useState([]);
  const [selected, setSelected] = useState(null);

  const load = useCallback(() => {
    listRuns().then(setRuns);
    if (selected?.id) {
      getRun(selected.id).then(setSelected);
    }
  }, [selected?.id]);

  useEffect(() => {
    load();
  }, []);

  useRunsSocket(() => load());

  const select = (run) => getRun(run.id).then(setSelected);
  const cancel = async (id) => {
    await cancelRun(id);
    load();
  };

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Simulation Monitor</h1>
          <div className="muted">Runs and callback execution history.</div>
        </div>
        <button className="btn secondary icon" onClick={load} title="Refresh"><RefreshCw size={17} /></button>
      </div>

      <div className="stack">
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Template</th>
                <th>Status</th>
                <th>Started</th>
                <th>Completed</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {runs.map((run) => (
                <tr key={run.id} onClick={() => select(run)}>
                  <td>{run.templateName}</td>
                  <td><span className="badge">{run.status}</span></td>
                  <td>{format(run.startedAt)}</td>
                  <td>{format(run.completedAt)}</td>
                  <td>
                    {run.status === 'RUNNING' && (
                      <button className="btn danger icon" onClick={(event) => { event.stopPropagation(); cancel(run.id); }} title="Cancel">
                        <Square size={15} />
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          {runs.length === 0 && <div className="empty">No runs yet.</div>}
        </div>

        {selected && (
          <section className="panel stack">
            <div>
              <div className="block-title">{selected.templateName}</div>
              <div className="muted">{selected.id}</div>
            </div>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Step</th>
                    <th>Status</th>
                    <th>Scheduled</th>
                    <th>Fired</th>
                    <th>Response</th>
                    <th>Payload</th>
                  </tr>
                </thead>
                <tbody>
                  {selected.executions.map((execution) => (
                    <tr key={execution.id}>
                      <td>{execution.stepOrder}</td>
                      <td><span className="badge">{execution.status}</span></td>
                      <td>{format(execution.scheduledAt)}</td>
                      <td>{format(execution.firedAt)}</td>
                      <td>{execution.responseCode ?? '-'}</td>
                      <td><code>{execution.firedPayload ?? '-'}</code></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>
        )}
      </div>
    </>
  );
}

function format(value) {
  return value ? new Date(value).toLocaleString() : '-';
}
