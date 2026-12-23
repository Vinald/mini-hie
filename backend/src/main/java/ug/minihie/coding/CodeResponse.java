package ug.minihie.coding;

// Shared response shape for both GET /codes/icd and GET /codes/loinc -
// an ICD entry and a LOINC entry are structurally identical (a code plus
// its display text), so one DTO serves both rather than two near-duplicates.
public record CodeResponse(String code, String display) {

    public static CodeResponse from(IcdCode icdCode) {
        return new CodeResponse(icdCode.getCode(), icdCode.getDisplay());
    }

    public static CodeResponse from(LoincCode loincCode) {
        return new CodeResponse(loincCode.getCode(), loincCode.getDisplay());
    }
}
