import { useEffect, useState } from "react";
import { ComboBox } from "@carbon/react";
import { useAuth } from "../auth/AuthContext";
import { searchIcdCodes, searchLoincCodes } from "../api/client";
import type { CodeResponse } from "../api/types";

// Searchable picker over the backend's seeded ICD-10 or LOINC subset (see
// docs/DESIGN.md Stage 3): clinicians type part of a name or code instead
// of scrolling a dropdown, and only a real code can be chosen.
export function CodePicker({
  id,
  system,
  label,
  onSelect,
}: {
  id: string;
  system: "icd" | "loinc";
  label: string;
  onSelect: (code: CodeResponse | null) => void;
}) {
  const { session } = useAuth();
  const [query, setQuery] = useState("");
  const [items, setItems] = useState<CodeResponse[]>([]);

  useEffect(() => {
    if (!session || query.trim().length < 2) return;
    const search = system === "icd" ? searchIcdCodes : searchLoincCodes;
    // Short delay so each keystroke doesn't fire its own request.
    const timer = setTimeout(() => {
      search(session.token, query.trim())
        .then(setItems)
        .catch(() => setItems([]));
    }, 250);
    return () => clearTimeout(timer);
  }, [session, system, query]);

  return (
    <ComboBox
      id={id}
      titleText={label}
      placeholder="Type at least 2 characters"
      items={items}
      itemToString={(item) => (item ? `${item.code} - ${item.display}` : "")}
      onInputChange={(text) => setQuery(text ?? "")}
      onChange={({ selectedItem }) => onSelect(selectedItem ?? null)}
    />
  );
}
