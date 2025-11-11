// Medication.java
package com.example.guardianconnect;

public class Medication {
    private String name;
    private String schedule;
    private String dosage;
    private String medicationId;

    public Medication() {}

    public Medication(String name, String schedule, String dosage) {
        this.name = name;
        this.schedule = schedule;
        this.dosage = dosage;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSchedule() { return schedule; }
    public void setSchedule(String schedule) { this.schedule = schedule; }

    public String getDosage() { return dosage; }
    public void setDosage(String dosage) { this.dosage = dosage; }

    public String getMedicationId() { return medicationId; }
    public void setMedicationId(String medicationId) { this.medicationId = medicationId; }
}