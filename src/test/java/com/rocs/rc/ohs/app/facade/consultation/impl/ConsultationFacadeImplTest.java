package com.rocs.rc.ohs.app.facade.consultation.impl;

import com.rocs.rc.ohs.app.model.consultation.Consultation;
import com.rocs.rc.ohs.app.model.enums.recordtype.RecordType;
import com.rocs.rc.ohs.app.model.medicine.MedicineStock;
import com.rocs.rc.ohs.app.model.person.Person;
import com.rocs.rc.ohs.app.model.personnel.Personnel;
import com.rocs.rc.ohs.app.model.prescription.Prescription;
import com.rocs.rc.ohs.data.dao.consultation.ConsultationDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests the {@link ConsultationFacadeImpl} class without a real database.
 */
class ConsultationFacadeImplTest {

    private static final String JOWAN_ID =
            "f04cac48-889d-4a62-9a2b-a274406ece20";

    private static final String STAFF_ID =
            "64ffaffe-79b5-4690-bbd4-587507b6859c";

    private static final String STOCK_ID =
            "70aaf305-a7f5-41f1-bd0a-6ad73c042be9";

    private static final LocalDateTime DATE =
            LocalDateTime.of(2026, 10, 20, 9, 30);

    private static final String DIAGNOSIS = "Bacterial throat infection";

    private static final String TREATMENT = "Antibiotic course and rest";

    private ConsultationDao consultationDao;

    private ConsultationFacadeImpl facade;

    private Person patient;

    private Personnel staff;

    @BeforeEach
    void setUp() {
        consultationDao = mock(ConsultationDao.class);
        patient = new Person();
        patient.setId(JOWAN_ID);
        staff = new Personnel();
        staff.setId(STAFF_ID);

        facade = new ConsultationFacadeImpl(consultationDao);
    }

    /**
     * Test save consultation with prescriptions.
     */
    @Test
    void testSaveConsultation() {
        Prescription prescription =
                newPrescription("500mg", "3 times a day", 2);

        Consultation saved = facade.saveConsultation(staff, patient,
                RecordType.CHECK_UP, DATE, DIAGNOSIS, TREATMENT,
                List.of(prescription));

        verify(consultationDao).add(saved);
        verify(consultationDao).addPrescription(prescription);
        assertNotNull(saved.getId());
        assertEquals(JOWAN_ID, saved.getPatient().getId());
        assertEquals(STAFF_ID, saved.getStaff().getId());
        assertEquals(RecordType.CHECK_UP, saved.getRecordType());
        assertEquals(DATE, saved.getConsultationDate());
        assertEquals(DIAGNOSIS, saved.getDiagnosis());
        assertEquals(TREATMENT, saved.getTreatment());

        assertNotNull(prescription.getId());
        assertEquals(saved, prescription.getConsultation());
        assertEquals(STAFF_ID, prescription.getPersonnel().getId());
        assertEquals(STOCK_ID, prescription.getMedicineStock().getId());
        assertEquals("500mg", prescription.getDose());
        assertEquals("3 times a day", prescription.getFrequency());
        assertEquals(2, prescription.getQuantityToDispense());
    }

    /**
     * Test nothing is saved when the diagnosis is missing.
     */
    @Test
    void testSaveWithoutDiagnosis() {
        Consultation saved = facade.saveConsultation(staff, patient,
                RecordType.CHECK_UP, DATE, " ", TREATMENT, List.of());

        assertNull(saved);
        verify(consultationDao, never()).add(any());
    }

    /**
     * Test find medicine stock by name.
     */
    @Test
    void testFindStock() {
        MedicineStock stock = new MedicineStock();
        stock.setId(STOCK_ID);
        when(consultationDao.findStocksByMedicineName("Amoxicillin 500mg"))
                .thenReturn(List.of(stock));

        assertEquals(STOCK_ID,
                facade.findMedicineStockByName("Amoxicillin 500mg").getId());
    }

    private Prescription newPrescription(String dose, String frequency,
                                         int quantity) {
        MedicineStock stock = new MedicineStock();
        stock.setId(STOCK_ID);
        Prescription prescription = new Prescription();
        prescription.setMedicineStock(stock);
        prescription.setDose(dose);
        prescription.setFrequency(frequency);
        prescription.setQuantityToDispense(quantity);
        return prescription;
    }
}
