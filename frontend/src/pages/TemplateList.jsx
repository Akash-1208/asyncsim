import { Link, useNavigate } from 'react-router-dom';
import { Edit, Plus, Play, RefreshCw, Trash2 } from 'lucide-react';
import { deleteTemplate, listTemplates, triggerSimulation } from '../api/asyncsimApi.js';
import { useEffect, useState } from 'react';

export default function TemplateList() {
  const [templates, setTemplates] = useState([]);
  const [loading, setLoading] = useState(true);
  const navigate = useNavigate();

  const load = () => {
    setLoading(true);
    listTemplates().then(setTemplates).finally(() => setLoading(false));
  };

  useEffect(() => {
    load();
  }, []);

  const remove = async (id) => {
    await deleteTemplate(id);
    load();
  };

  const trigger = async (template) => {
    const demo = buildDemoTrigger(template);
    await triggerSimulation(template.name, JSON.stringify(demo.body, null, 2), template.triggerHttpMethod ?? 'POST', {
      url: demo.url,
      queryParams: demo.queryParams
    });
    navigate('/runs');
  };

  return (
    <>
      <div className="page-head">
        <div>
          <h1>Templates</h1>
          <div className="muted">Configured vendor conversations.</div>
        </div>
        <div className="toolbar">
          <button className="btn secondary icon" onClick={load} title="Refresh"><RefreshCw size={17} /></button>
          <Link className="btn" to="/templates/new"><Plus size={17} /> New Template</Link>
        </div>
      </div>

      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Name</th>
              <th>Mode</th>
              <th>Trigger</th>
              <th>Path</th>
              <th>Destination</th>
              <th>Steps</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {templates.map((template) => (
              <tr key={template.id}>
                <td>
                  <strong>{template.name}</strong>
                  <div className="muted">{template.description}</div>
                </td>
                <td><span className="badge">{template.deliveryMode}</span></td>
                <td><span className="badge">{template.triggerHttpMethod ?? 'POST'}</span></td>
                <td>{template.triggerPath}</td>
                <td>{destination(template)}</td>
                <td>{template.steps?.length ?? 0}</td>
                <td>
                  <div className="toolbar">
                    <button className="btn secondary icon" onClick={() => trigger(template)} title="Trigger"><Play size={16} /></button>
                    <Link className="btn secondary icon" to={`/templates/${template.id}/edit`} title="Edit"><Edit size={16} /></Link>
                    <button className="btn danger icon" onClick={() => remove(template.id)} title="Delete"><Trash2 size={16} /></button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
        {!loading && templates.length === 0 && <div className="empty">No templates yet.</div>}
        {loading && <div className="empty">Loading templates...</div>}
      </div>
    </>
  );
}

function destination(template) {
  if (template.deliveryMode === 'HTTP') {
    return template.targetUrl;
  }
  if (template.deliveryMode === 'WAMP') {
    return `${template.wampEndpoint} | ${template.wampRealm} | ${template.wampTopic}`;
  }
  return template.wsTopic;
}

function buildDemoTrigger(template) {
  const body = {};
  const queryParams = {};
  let url = template.triggerPath || `/${template.name}`;

  for (const mapping of template.variableMappings ?? []) {
    const value = demoValue(mapping.name);
    const queryMatch = mapping.jsonPath?.match(/^\$\.query\.([A-Za-z0-9_-]+)$/);
    const pathMatch = mapping.jsonPath?.match(/^\$\.path\.variables\.([A-Za-z0-9_-]+)$/);
    const bodyMatch = mapping.jsonPath?.match(/^\$\.([A-Za-z0-9_-]+)$/);

    if (queryMatch) {
      queryParams[queryMatch[1]] = value;
    } else if (pathMatch) {
      url = url.replace(`{${pathMatch[1]}}`, encodeURIComponent(value));
    } else if (bodyMatch) {
      body[bodyMatch[1]] = value;
    } else {
      body[mapping.name] = value;
    }
  }

  return {
    body,
    queryParams,
    url
  };
}

function demoValue(name) {
  if (name?.toLowerCase().includes('task')) {
    return `REQ-${Date.now()}`;
  }
  return 'demo';
}
