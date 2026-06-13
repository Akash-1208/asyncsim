import { Link, useNavigate, useParams } from 'react-router-dom';
import { Plus, Save, Trash2 } from 'lucide-react';
import { createTemplate, getTemplate, updateTemplate } from '../api/asyncsimApi.js';
import { useEffect, useState } from 'react';

const emptyTemplate = {
  name: '',
  description: '',
  deliveryMode: 'HTTP',
  triggerHttpMethod: 'POST',
  triggerPath: '/v2/operations',
  targetUrl: 'http://localhost:8081/api/callback',
  wsTopic: '/topic/missions',
  wampEndpoint: '/api/fleet/wamp/',
  wampRealm: 'default',
  wampTopic: 'v2.missions',
  variableMappings: [{ name: 'taskId', source: 'BODY', selector: '$.taskId', type: 'ANY', optional: false }],
  autoMapBody: false,
  immediateResponseStatus: 202,
  immediateResponseBody: '{ "taskId": "{{taskId}}", "accepted": true }',
  steps: [
    {
      stepOrder: 1,
      delaySeconds: 2,
      payloadTemplate: '{ "taskId": "{{taskId}}", "status": "ACCEPTED" }',
      failureMode: 'NONE',
      failureConfig: {}
    }
  ],
  // F2 — RPC Discriminator
  rpcDiscriminatorPath: '',
  rpcDiscriminatorValue: '',
  // F3 — Linked Template
  dependsOnTemplate: '',
  dependsOnMatchPath: '',
  dependsOnMatchVar: '',
  // F4 — Assertions
  assertions: [],
  assertionFailureStatus: 400,
  assertionFailureBody: ''
};

const statusOptions = [
  [200, '200 OK'],
  [201, '201 Created'],
  [202, '202 Accepted'],
  [204, '204 No Content'],
  [400, '400 Bad Request'],
  [401, '401 Unauthorized'],
  [403, '403 Forbidden'],
  [404, '404 Not Found'],
  [409, '409 Conflict'],
  [422, '422 Unprocessable Entity'],
  [429, '429 Too Many Requests'],
  [500, '500 Internal Server Error'],
  [502, '502 Bad Gateway'],
  [503, '503 Service Unavailable']
];

const ASSERTION_RULE_TYPES = [
  { value: 'exists',  label: 'Exists (field must be present)' },
  { value: 'oneOf',   label: 'One Of (value must be in list)' },
  { value: 'matches', label: 'Matches (regex pattern)' }
];

const MAPPING_TYPES = ['ANY', 'STRING', 'NUMBER', 'BOOLEAN', 'UUID'];

const mappingFromJsonPath = (mapping) => {
  const jsonPath = mapping.jsonPath ?? '$.';
  const queryMatch = jsonPath.match(/^\$\.query\.([A-Za-z0-9_-]+)$/);
  const pathMatch = jsonPath.match(/^\$\.path\.variables\.([A-Za-z0-9_-]+)$/);

  if (queryMatch) {
    return { ...mapping, source: 'QUERY', selector: queryMatch[1], type: mapping.type ?? 'ANY', optional: mapping.optional ?? false };
  }
  if (pathMatch) {
    return { ...mapping, source: 'PATH', selector: pathMatch[1], type: mapping.type ?? 'ANY', optional: mapping.optional ?? false };
  }
  return { ...mapping, source: 'BODY', selector: jsonPath, type: mapping.type ?? 'ANY', optional: mapping.optional ?? false };
};

const mappingToJsonPath = (mapping) => {
  const base = { name: mapping.name, type: mapping.type ?? 'ANY', optional: mapping.optional ?? false };
  if (mapping.source === 'QUERY') {
    return { ...base, jsonPath: `$.query.${mapping.selector}` };
  }
  if (mapping.source === 'PATH') {
    return { ...base, jsonPath: `$.path.variables.${mapping.selector || mapping.name}` };
  }
  return { ...base, jsonPath: mapping.selector || mapping.jsonPath || '$.' };
};

/** Derive the rule type from an AssertionRule object.
 *  Uses the presence of the key (not a truthy value check) so that
 *  an empty oneOf [] or empty matches '' still resolve correctly. */
const assertionRuleType = (rule) => {
  if (rule.oneOf !== null && rule.oneOf !== undefined) return 'oneOf';
  if (rule.matches !== null && rule.matches !== undefined) return 'matches';
  return 'exists';
};

export default function TemplateBuilder() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [form, setForm] = useState(emptyTemplate);

  useEffect(() => {
    if (id) {
      getTemplate(id).then((template) => setForm({
        ...emptyTemplate,
        ...template,
        variableMappings: template.variableMappings?.map(mappingFromJsonPath) ?? [],
        autoMapBody: template.autoMapBody ?? false,
        steps: template.steps?.map(({ id: stepId, ...step }) => step) ?? [],
        assertions: template.assertions ?? [],
        rpcDiscriminatorPath: template.rpcDiscriminatorPath ?? '',
        rpcDiscriminatorValue: template.rpcDiscriminatorValue ?? '',
        dependsOnTemplate: template.dependsOnTemplate ?? '',
        dependsOnMatchPath: template.dependsOnMatchPath ?? '',
        dependsOnMatchVar: template.dependsOnMatchVar ?? '',
        assertionFailureStatus: template.assertionFailureStatus ?? 400,
        assertionFailureBody: template.assertionFailureBody ?? ''
      }));
    }
  }, [id]);

  const set = (name, value) => setForm((current) => ({ ...current, [name]: value }));

  // ── Variable Mappings ──────────────────────────────────────────────────────
  const setMapping = (index, changes) => {
    setForm((current) => {
      const next = [...current.variableMappings];
      next[index] = { ...next[index], ...changes };
      return { ...current, variableMappings: next };
    });
  };
  const addMapping = () => set('variableMappings', [...form.variableMappings, { name: '', source: 'BODY', selector: '$.', type: 'ANY', optional: false }]);
  const removeMapping = (index) => set('variableMappings', form.variableMappings.filter((_, i) => i !== index));

  // ── Callback Steps ─────────────────────────────────────────────────────────
  const setStep = (index, name, value) => {
    const next = [...form.steps];
    next[index] = { ...next[index], [name]: value };
    set('steps', next.map((step, i) => ({ ...step, stepOrder: i + 1 })));
  };
  const addStep = (afterIndex) => {
    const next = [...form.steps];
    next.splice(afterIndex + 1, 0, {
      stepOrder: afterIndex + 2,
      delaySeconds: 5,
      payloadTemplate: '{ "taskId": "{{taskId}}", "status": "NEXT" }',
      failureMode: 'NONE',
      failureConfig: {}
    });
    set('steps', next.map((step, i) => ({ ...step, stepOrder: i + 1 })));
  };
  const removeStep = (index) => {
    set('steps', form.steps.filter((_, i) => i !== index).map((step, i) => ({ ...step, stepOrder: i + 1 })));
  };

  // ── F4 Assertions ──────────────────────────────────────────────────────────
  const setAssertion = (index, changes) => {
    setForm((current) => {
      const next = [...current.assertions];
      next[index] = { ...next[index], ...changes };
      return { ...current, assertions: next };
    });
  };
  const addAssertion = () =>
    set('assertions', [...form.assertions, { path: '$.', exists: true, oneOf: null, matches: null }]);
  const removeAssertion = (index) =>
    set('assertions', form.assertions.filter((_, i) => i !== index));

  const handleAssertionTypeChange = (index, ruleType) => {
    const base = { path: form.assertions[index]?.path ?? '$.' };
    if (ruleType === 'exists')  setAssertion(index, { ...base, exists: true,  oneOf: null, matches: null });
    if (ruleType === 'oneOf')   setAssertion(index, { ...base, exists: null,  oneOf: [],   matches: null });
    if (ruleType === 'matches') setAssertion(index, { ...base, exists: null,  oneOf: null, matches: '' });
  };

  // ── Save ───────────────────────────────────────────────────────────────────
  const save = async (event) => {
    event.preventDefault();
    const payload = {
      ...form,
      triggerHttpMethod: form.triggerHttpMethod ?? 'POST',
      variableMappings: form.variableMappings.map(mappingToJsonPath),
      immediateResponseStatus: Number(form.immediateResponseStatus),
      // F2 — send null when blank so the server stores null
      rpcDiscriminatorPath:  form.rpcDiscriminatorPath  || null,
      rpcDiscriminatorValue: form.rpcDiscriminatorValue || null,
      // F3
      dependsOnTemplate:  form.dependsOnTemplate  || null,
      dependsOnMatchPath: form.dependsOnMatchPath || null,
      dependsOnMatchVar:  form.dependsOnMatchVar  || null,
      // F4
      assertions: form.assertions,
      assertionFailureStatus: Number(form.assertionFailureStatus) || 400,
      assertionFailureBody: form.assertionFailureBody || null,
      steps: form.steps.map((step) => ({
        ...step,
        delaySeconds: Number(step.delaySeconds),
        failureConfig: step.failureMode === 'DELAY' ? step.failureConfig : {}
      }))
    };
    id ? await updateTemplate(id, payload) : await createTemplate(payload);
    navigate('/');
  };

  return (
    <>
      <div className="page-head">
        <div>
          <h1>{id ? 'Edit Template' : 'Template Builder'}</h1>
          <div className="muted">Build the vendor conversation in execution order.</div>
        </div>
      </div>

      <form className="stack" onSubmit={save}>
        {/* ── Core Settings ── */}
        <section className="panel form-grid">
          <Field label="Template Name">
            <input value={form.name} onChange={(e) => set('name', e.target.value)} required />
          </Field>
          <Field label="Delivery Mode">
            <select value={form.deliveryMode} onChange={(e) => set('deliveryMode', e.target.value)}>
              <option value="HTTP">HTTP</option>
              <option value="WEBSOCKET">STOMP WebSocket</option>
              <option value="WAMP">WAMP WebSocket</option>
            </select>
          </Field>
          <Field label="Description" full>
            <input value={form.description ?? ''} onChange={(e) => set('description', e.target.value)} />
          </Field>
          <Field label="Trigger Path" full>
            <input value={form.triggerPath ?? ''} onChange={(e) => set('triggerPath', e.target.value)} required />
          </Field>
          <Field label="Trigger Method">
            <select value={form.triggerHttpMethod ?? 'POST'} onChange={(e) => set('triggerHttpMethod', e.target.value)}>
              <option value="GET">GET</option>
              <option value="POST">POST</option>
              <option value="PUT">PUT</option>
              <option value="PATCH">PATCH</option>
              <option value="DELETE">DELETE</option>
            </select>
          </Field>
          {form.deliveryMode === 'HTTP' ? (
            <Field label="Target URL">
              <input value={form.targetUrl ?? ''} onChange={(e) => set('targetUrl', e.target.value)} required />
            </Field>
          ) : form.deliveryMode === 'WEBSOCKET' ? (
            <Field label="WebSocket Topic" full>
              <input value={form.wsTopic ?? ''} onChange={(e) => set('wsTopic', e.target.value)} required />
            </Field>
          ) : (
            <>
              <Field label="WAMP Endpoint">
                <input value={form.wampEndpoint ?? ''} onChange={(e) => set('wampEndpoint', e.target.value)} required />
              </Field>
              <Field label="WAMP Realm">
                <input value={form.wampRealm ?? ''} onChange={(e) => set('wampRealm', e.target.value)} required />
              </Field>
              <Field label="WAMP Topic" full>
                <input value={form.wampTopic ?? ''} onChange={(e) => set('wampTopic', e.target.value)} required />
              </Field>
            </>
          )}
        </section>

        {/* ── F2: RPC Discriminator ── */}
        <section className="panel stack">
          <div className="block-title">
            RPC Discriminator
            <span className="badge" style={{ marginLeft: 8 }}>Optional</span>
          </div>
          <div className="muted" style={{ marginBottom: 8 }}>
            Route requests on the same URL to different templates based on a body field value.
            Example: <code>$.method</code> = <code>createMission</code>.
            Leave both empty if not needed.
          </div>
          <div className="form-grid">
            <Field label="Discriminator JSONPath">
              <input
                placeholder="e.g. $.method"
                value={form.rpcDiscriminatorPath ?? ''}
                onChange={(e) => set('rpcDiscriminatorPath', e.target.value)}
              />
            </Field>
            <Field label="Expected Value">
              <input
                placeholder="e.g. createMission"
                value={form.rpcDiscriminatorValue ?? ''}
                onChange={(e) => set('rpcDiscriminatorValue', e.target.value)}
              />
            </Field>
          </div>
        </section>

        {/* ── F3: Linked Template ── */}
        <section className="panel stack">
          <div className="block-title">
            Linked Template
            <span className="badge" style={{ marginLeft: 8 }}>Optional</span>
          </div>
          <div className="muted" style={{ marginBottom: 8 }}>
            Merge variables from a prior run into this run's context. The prior run's pending
            callbacks are cancelled. Use this to model cancel / override flows where this template
            depends on state created by another template.
          </div>
          <div className="form-grid">
            <Field label="Depends On Template (name)" full>
              <input
                placeholder="e.g. otto-create-mission"
                value={form.dependsOnTemplate ?? ''}
                onChange={(e) => set('dependsOnTemplate', e.target.value)}
              />
            </Field>
            <Field label="Match Path in This Request">
              <input
                placeholder="e.g. $.params.missionId"
                value={form.dependsOnMatchPath ?? ''}
                onChange={(e) => set('dependsOnMatchPath', e.target.value)}
              />
            </Field>
            <Field label="Match Variable in Prior Run">
              <input
                placeholder="e.g. missionId"
                value={form.dependsOnMatchVar ?? ''}
                onChange={(e) => set('dependsOnMatchVar', e.target.value)}
              />
            </Field>
          </div>
        </section>

        {/* ── Variable Mappings ── */}
        <section className="panel stack">
          <div className="block-title">Variable Mappings</div>
          <div className="muted" style={{ marginBottom: 8 }}>
            Extract values from the incoming request. Use <code>{'{{varName}}'}</code> in payloads.
            Dynamic functions: <code>{'{{$randomUUID}}'}</code>, <code>{'{{$timestamp}}'}</code>,{' '}
            <code>{'{{$isoDate}}'}</code>, <code>{'{{$randomInt}}'}</code> generate fresh values at
            render time and are stable across all steps in a run.
          </div>

          {/* Auto-map toggle */}
          <label className="field" style={{ flexDirection: 'row', alignItems: 'center', gap: 10, cursor: 'pointer' }}>
            <input
              type="checkbox"
              checked={form.autoMapBody ?? false}
              onChange={(e) => set('autoMapBody', e.target.checked)}
              style={{ width: 'auto', accentColor: 'var(--accent)' }}
            />
            <span style={{ fontWeight: 500 }}>
              Auto-map body fields
              <span className="muted" style={{ fontWeight: 400, marginLeft: 6 }}>
                — automatically extract every top-level request body field into the variable map (type ANY).
                Explicit mappings below override auto-mapped values with the same name.
              </span>
            </span>
          </label>

          {form.variableMappings.map((mapping, index) => (
            <div className="row" key={index} style={{ flexWrap: 'wrap', alignItems: 'flex-end' }}>
              <Field label="Name">
                <input value={mapping.name} onChange={(e) => setMapping(index, { name: e.target.value })} />
              </Field>
              <Field label="Source">
                <select value={mapping.source ?? 'BODY'} onChange={(e) => {
                  const source = e.target.value;
                  setMapping(index, {
                    source,
                    selector: source === 'BODY' ? '$.' : mapping.name
                  });
                }}>
                  <option value="BODY">Body</option>
                  <option value="QUERY">Query Param</option>
                  <option value="PATH">Path Segment</option>
                </select>
              </Field>
              <Field label={mapping.source === 'QUERY' ? 'Query Param Name' : mapping.source === 'PATH' ? 'Path Variable Name' : 'Body JSONPath'}>
                <input
                  type="text"
                  value={mapping.selector ?? mapping.jsonPath ?? '$.'}
                  onChange={(e) => setMapping(index, { selector: e.target.value })}
                />
              </Field>
              <Field label="Type">
                <select
                  value={mapping.type ?? 'ANY'}
                  onChange={(e) => setMapping(index, { type: e.target.value })}
                  title="Validate the extracted value against this type at trigger time"
                >
                  {MAPPING_TYPES.map((t) => (
                    <option key={t} value={t}>{t}</option>
                  ))}
                </select>
              </Field>
              <label className="field" style={{ flexDirection: 'row', alignItems: 'center', gap: 6, cursor: 'pointer' }}>
                <input
                  type="checkbox"
                  checked={mapping.optional ?? false}
                  onChange={(e) => setMapping(index, { optional: e.target.checked })}
                  style={{ width: 'auto', accentColor: 'var(--accent)' }}
                />
                <span>Optional</span>
              </label>
              <button type="button" className="btn danger icon" onClick={() => removeMapping(index)} title="Remove mapping"><Trash2 size={16} /></button>
            </div>
          ))}
          <button type="button" className="btn secondary" onClick={addMapping}><Plus size={16} /> Add Mapping</button>
        </section>

        {/* ── F4: Request Assertions ── */}
        <section className="panel stack">
          <div className="block-title">
            Request Assertions
            <span className="badge" style={{ marginLeft: 8 }}>Optional</span>
          </div>
          <div className="muted" style={{ marginBottom: 8 }}>
            Validate the incoming request before processing. If any assertion fails, AsyncSim
            returns the configured failure status and body immediately — no simulation run is created.
          </div>
          {form.assertions.map((rule, index) => (
            <div className="row" key={index} style={{ alignItems: 'flex-start', flexWrap: 'wrap', gap: 8 }}>
              <Field label="JSONPath">
                <input
                  placeholder="e.g. $.method"
                  value={rule.path ?? '$.'}
                  onChange={(e) => setAssertion(index, { path: e.target.value })}
                />
              </Field>
              <Field label="Rule Type">
                <select
                  value={assertionRuleType(rule)}
                  onChange={(e) => handleAssertionTypeChange(index, e.target.value)}
                >
                  {ASSERTION_RULE_TYPES.map(({ value, label }) => (
                    <option key={value} value={value}>{label}</option>
                  ))}
                </select>
              </Field>
              {assertionRuleType(rule) === 'oneOf' && (
                <Field label="Allowed Values (comma-separated)" full>
                  <input
                    placeholder="e.g. createMission,cancelMission"
                    value={(rule.oneOf ?? []).join(',')}
                    onChange={(e) =>
                      setAssertion(index, { oneOf: e.target.value.split(',').map((v) => v.trim()).filter(Boolean) })
                    }
                  />
                </Field>
              )}
              {assertionRuleType(rule) === 'matches' && (
                <Field label="Regex Pattern" full>
                  <input
                    placeholder="e.g. ^[0-9a-f-]{36}$"
                    value={rule.matches ?? ''}
                    onChange={(e) => setAssertion(index, { matches: e.target.value })}
                  />
                </Field>
              )}
              <button
                type="button"
                className="btn danger icon"
                onClick={() => removeAssertion(index)}
                title="Remove assertion"
              >
                <Trash2 size={16} />
              </button>
            </div>
          ))}
          <button type="button" className="btn secondary" onClick={addAssertion}><Plus size={16} /> Add Assertion</button>

          {form.assertions.length > 0 && (
            <div className="form-grid" style={{ marginTop: 12 }}>
              <Field label="Failure Status">
                <select
                  value={form.assertionFailureStatus ?? 400}
                  onChange={(e) => set('assertionFailureStatus', e.target.value)}
                >
                  {statusOptions.map(([code, label]) => (
                    <option key={code} value={code}>{label}</option>
                  ))}
                </select>
              </Field>
              <Field label="Failure Body (optional)" full>
                <textarea
                  placeholder='{ "error": "Invalid request" }'
                  value={form.assertionFailureBody ?? ''}
                  onChange={(e) => set('assertionFailureBody', e.target.value)}
                />
              </Field>
            </div>
          )}
        </section>

        {/* ── Block 1: Immediate Response ── */}
        <section className="block">
          <div className="block-head">
            <div className="block-title">Block 1 - Immediate Response</div>
            <span className="badge">Synchronous</span>
          </div>
          <div className="form-grid">
            <Field label="Status">
              <select value={form.immediateResponseStatus} onChange={(e) => set('immediateResponseStatus', e.target.value)}>
                {statusOptions.map(([code, label]) => (
                  <option key={code} value={code}>{label}</option>
                ))}
              </select>
            </Field>
            <Field label="Body" full>
              <textarea value={form.immediateResponseBody ?? ''} onChange={(e) => set('immediateResponseBody', e.target.value)} />
            </Field>
          </div>
        </section>

        {/* ── Callback Steps ── */}
        {form.steps.map((step, index) => (
          <section className="block" key={index}>
            <div className="block-head">
              <div className="block-title">Block {index + 2} - Callback</div>
              <button type="button" className="btn danger icon" onClick={() => removeStep(index)} title="Remove callback"><Trash2 size={16} /></button>
            </div>
            <div className="form-grid">
              <Field label="Wait Seconds After Previous Block">
                <input type="number" min="0" value={step.delaySeconds} onChange={(e) => setStep(index, 'delaySeconds', e.target.value)} />
              </Field>
              <Field label="Failure Mode">
                <select value={step.failureMode} onChange={(e) => setStep(index, 'failureMode', e.target.value)}>
                  <option value="NONE">None</option>
                  <option value="DELAY">Delay</option>
                  <option value="DUPLICATE">Duplicate</option>
                  <option value="DROP">Drop</option>
                  <option value="INVALID_PAYLOAD">Invalid Payload</option>
                </select>
              </Field>
              {step.failureMode === 'DELAY' && (
                <Field label="Extra Delay Seconds" full>
                  <input type="number" min="1" value={step.failureConfig.extraDelaySeconds ?? 5} onChange={(e) => setStep(index, 'failureConfig', { extraDelaySeconds: Number(e.target.value) })} />
                </Field>
              )}
              <Field label="Payload" full>
                <textarea value={step.payloadTemplate} onChange={(e) => setStep(index, 'payloadTemplate', e.target.value)} />
              </Field>
            </div>
            <button type="button" className="btn secondary" onClick={() => addStep(index)}><Plus size={16} /> Add Callback</button>
          </section>
        ))}

        <div className="toolbar">
          <button className="btn" type="submit"><Save size={16} /> Save Template</button>
          <Link className="btn secondary" to="/">Cancel</Link>
        </div>
      </form>
    </>
  );
}

function Field({ label, full, children }) {
  return (
    <label className={`field ${full ? 'full' : ''}`}>
      <span>{label}</span>
      {children}
    </label>
  );
}
