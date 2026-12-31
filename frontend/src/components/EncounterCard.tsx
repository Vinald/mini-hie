import { useState, type FormEvent } from "react";
import { Tile, Stack, Tag, Button, TextInput, NumberInput, Select, SelectItem, InlineNotification } from "@carbon/react";
import { useAuth } from "../auth/AuthContext";
import { ApiError, createCondition, createObservation, createServiceRequest } from "../api/client";
import { CodePicker } from "./CodePicker";
import type {
  CodeResponse,
  ConditionResponse,
  EncounterResponse,
  LabHistoryEntry,
  ObservationResponse,
  ObservationStatus,
} from "../api/types";

function formatResult(result: ObservationResponse): string {
  const value = result.valueQuantity !== null ? `${result.valueQuantity} ${result.valueUnit ?? ""}`.trim() : result.valueString;
  return `${value} (${result.status.toLowerCase()}, ${new Date(result.resultedAt).toLocaleString()})`;
}

// One visit with everything recorded against it: diagnoses, lab orders
// and their results. Recording is only offered to a clinician at the
// visit's own clinic - the backend enforces the same rule
// (CurrentUserProvider.requireClinic), this just avoids offering a form
// that would be rejected.
export function EncounterCard({
  encounter,
  clinicName,
  conditions,
  labs,
  onChanged,
}: {
  encounter: EncounterResponse;
  clinicName: string;
  conditions: ConditionResponse[];
  labs: LabHistoryEntry[];
  onChanged: () => void;
}) {
  const { session } = useAuth();
  const canRecord = session?.role === "CLINICIAN" && session.clinicId === encounter.clinicId;
  const [diagnosis, setDiagnosis] = useState<CodeResponse | null>(null);
  const [labTest, setLabTest] = useState<CodeResponse | null>(null);
  const [adding, setAdding] = useState<"diagnosis" | "lab" | null>(null);
  const [error, setError] = useState<string | null>(null);

  async function run(action: () => Promise<unknown>) {
    setError(null);
    try {
      await action();
      setAdding(null);
      onChanged();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "action failed");
    }
  }

  function addDiagnosis(event: FormEvent) {
    event.preventDefault();
    if (!session || !diagnosis) return;
    run(() => createCondition(session.token, encounter.id, diagnosis.code));
  }

  function orderLab(event: FormEvent) {
    event.preventDefault();
    if (!session || !labTest) return;
    run(() => createServiceRequest(session.token, encounter.id, labTest.code));
  }

  return (
    <Tile className="mini-hie-encounter">
      <Stack gap={5}>
        <div className="mini-hie-encounter-header">
          <strong>{new Date(encounter.startedAt).toLocaleString()}</strong>
          <Tag type="blue" size="sm">
            {encounter.encounterClass.toLowerCase()}
          </Tag>
          <Tag type={encounter.status === "FINISHED" ? "gray" : "green"} size="sm">
            {encounter.status.toLowerCase().replace("_", " ")}
          </Tag>
          <span className="mini-hie-muted">{clinicName}</span>
        </div>
        {encounter.reasonText && <p>{encounter.reasonText}</p>}

        <div>
          <h5>Diagnoses</h5>
          {conditions.length === 0 ? (
            <p className="mini-hie-muted">None recorded.</p>
          ) : (
            <ul className="mini-hie-list">
              {conditions.map((c) => (
                <li key={c.id}>
                  <Tag type="purple" size="sm">
                    {c.icdCode}
                  </Tag>{" "}
                  {c.icdDisplay}
                </li>
              ))}
            </ul>
          )}
          {canRecord && adding !== "diagnosis" && (
            <Button kind="ghost" size="sm" onClick={() => setAdding("diagnosis")}>
              Add diagnosis
            </Button>
          )}
          {canRecord && adding === "diagnosis" && (
            <form onSubmit={addDiagnosis} className="mini-hie-inline-form">
              <CodePicker id={`icd-${encounter.id}`} system="icd" label="Diagnosis (ICD-10)" onSelect={setDiagnosis} />
              <Button type="submit" size="md" disabled={!diagnosis}>
                Add
              </Button>
              <Button kind="ghost" size="md" onClick={() => setAdding(null)}>
                Cancel
              </Button>
            </form>
          )}
        </div>

        <div>
          <h5>Lab tests</h5>
          {labs.length === 0 ? (
            <p className="mini-hie-muted">None ordered.</p>
          ) : (
            <Stack gap={4}>
              {labs.map((entry) => (
                <LabOrder key={entry.order.id} entry={entry} canRecord={canRecord} onChanged={onChanged} />
              ))}
            </Stack>
          )}
          {canRecord && adding !== "lab" && (
            <Button kind="ghost" size="sm" onClick={() => setAdding("lab")}>
              Order lab test
            </Button>
          )}
          {canRecord && adding === "lab" && (
            <form onSubmit={orderLab} className="mini-hie-inline-form">
              <CodePicker id={`loinc-${encounter.id}`} system="loinc" label="Lab test (LOINC)" onSelect={setLabTest} />
              <Button type="submit" size="md" disabled={!labTest}>
                Order
              </Button>
              <Button kind="ghost" size="md" onClick={() => setAdding(null)}>
                Cancel
              </Button>
            </form>
          )}
        </div>

        {error && <InlineNotification kind="error" title="Error" subtitle={error} lowContrast hideCloseButton />}
      </Stack>
    </Tile>
  );
}

function LabOrder({ entry, canRecord, onChanged }: { entry: LabHistoryEntry; canRecord: boolean; onChanged: () => void }) {
  const { session } = useAuth();
  const { order, results } = entry;
  const [kind, setKind] = useState<"quantity" | "text">("quantity");
  const [quantity, setQuantity] = useState<number | "">("");
  const [unit, setUnit] = useState("");
  const [text, setText] = useState("");
  const [status, setStatus] = useState<ObservationStatus>("FINAL");
  const [open, setOpen] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (!session) return;
    setError(null);
    try {
      await createObservation(
        session.token,
        order.id,
        kind === "quantity"
          ? { valueQuantity: Number(quantity), valueUnit: unit || undefined, status }
          : { valueString: text, status },
      );
      setOpen(false);
      setQuantity("");
      setUnit("");
      setText("");
      onChanged();
    } catch (e) {
      setError(e instanceof ApiError ? e.message : "failed to record result");
    }
  }

  return (
    <div className="mini-hie-lab-order">
      <div className="mini-hie-encounter-header">
        <Tag type="teal" size="sm">
          {order.loincCode}
        </Tag>
        <span>{order.loincDisplay}</span>
        <Tag type={order.status === "COMPLETED" ? "green" : "warm-gray"} size="sm">
          {order.status.toLowerCase()}
        </Tag>
      </div>
      {results.length > 0 && (
        <ul className="mini-hie-list">
          {results.map((r) => (
            <li key={r.id}>{formatResult(r)}</li>
          ))}
        </ul>
      )}
      {canRecord && !open && (
        <Button kind="ghost" size="sm" onClick={() => setOpen(true)}>
          Record result
        </Button>
      )}
      {canRecord && open && (
        <form onSubmit={handleSubmit}>
          <Stack gap={4}>
            <Stack gap={4} orientation="horizontal">
              <Select id={`kind-${order.id}`} labelText="Result type" value={kind} onChange={(e) => setKind(e.target.value as "quantity" | "text")}>
                <SelectItem value="quantity" text="Number" />
                <SelectItem value="text" text="Text" />
              </Select>
              <Select id={`status-${order.id}`} labelText="Status" value={status} onChange={(e) => setStatus(e.target.value as ObservationStatus)}>
                <SelectItem value="FINAL" text="Final" />
                <SelectItem value="PRELIMINARY" text="Preliminary" />
                <SelectItem value="CORRECTED" text="Corrected" />
              </Select>
            </Stack>
            {kind === "quantity" ? (
              <Stack gap={4} orientation="horizontal">
                <NumberInput
                  id={`value-${order.id}`}
                  label="Value"
                  value={quantity}
                  step={0.1}
                  allowEmpty
                  hideSteppers
                  onChange={(_e, { value }) => setQuantity(value === "" ? "" : Number(value))}
                  required
                />
                <TextInput id={`unit-${order.id}`} labelText="Unit" value={unit} onChange={(e) => setUnit(e.target.value)} />
              </Stack>
            ) : (
              <TextInput id={`text-${order.id}`} labelText="Result" value={text} onChange={(e) => setText(e.target.value)} required />
            )}
            {error && <InlineNotification kind="error" title="Error" subtitle={error} lowContrast hideCloseButton />}
            <Stack gap={3} orientation="horizontal">
              <Button type="submit" size="sm">
                Save result
              </Button>
              <Button kind="ghost" size="sm" onClick={() => setOpen(false)}>
                Cancel
              </Button>
            </Stack>
          </Stack>
        </form>
      )}
    </div>
  );
}
