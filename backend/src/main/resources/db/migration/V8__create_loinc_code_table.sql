-- A small curated subset of LOINC lab tests relevant to a general clinic -
-- same reasoning as icd_code: the full ~100,000-term code system is
-- overkill for this project. See docs/DESIGN.md Stage 3.
CREATE TABLE loinc_code (
    code VARCHAR(16) PRIMARY KEY,
    display VARCHAR(255) NOT NULL
);

INSERT INTO loinc_code (code, display) VALUES
    ('718-7', 'Hemoglobin [Mass/volume] in Blood'),
    ('4544-3', 'Hematocrit [Volume Fraction] of Blood'),
    ('6690-2', 'Leukocytes [#/volume] in Blood'),
    ('777-3', 'Platelets [#/volume] in Blood'),
    ('2345-7', 'Glucose [Mass/volume] in Serum or Plasma'),
    ('2160-0', 'Creatinine [Mass/volume] in Serum or Plasma'),
    ('3094-0', 'Urea nitrogen [Mass/volume] in Serum or Plasma'),
    ('1742-6', 'Alanine aminotransferase [Enzymatic activity/volume] in Serum or Plasma'),
    ('1920-8', 'Aspartate aminotransferase [Enzymatic activity/volume] in Serum or Plasma'),
    ('20507-0', 'Malaria smear'),
    ('55277-8', 'Malaria rapid antigen test'),
    ('75622-1', 'HIV 1 and 2 antibody rapid test'),
    ('8116-6', 'CD4+ cells [#/volume] in Blood'),
    ('5811-5', 'Specific gravity of Urine'),
    ('5804-0', 'Protein [Presence] in Urine by Test strip'),
    ('2514-8', 'Glucose [Presence] in Urine by Test strip'),
    ('19080-1', 'Rapid plasma reagin (RPR) test'),
    ('2524-7', 'Lactate [Mass/volume] in Serum or Plasma'),
    ('2951-2', 'Sodium [Moles/volume] in Serum or Plasma'),
    ('2823-3', 'Potassium [Moles/volume] in Serum or Plasma'),
    ('8480-6', 'Systolic blood pressure'),
    ('8462-4', 'Diastolic blood pressure'),
    ('8310-5', 'Body temperature'),
    ('29463-7', 'Body weight'),
    ('8302-2', 'Body height');
