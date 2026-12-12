-- ============================================================================
-- Emergency Response & Ambulance Dispatch Management System
-- Seed / Sample Data (Dhaka Control Center: Dhaka Metro, Mirpur, Savar)
-- Academic demonstration seed accounts:
--   Admin:       shaharia@gmail.com     / bubt1234
--   Dispatcher:  inteshar@gmail.com     / bubt1234
--   Operator:    biplob@gmail.com       / bubt1234
--   Ambulance:   fahad@gmail.com        / bubt1234
--   Public User: tanvir@gmail.com       / bubt1234
-- ============================================================================

USE ers_control_center;

-- 1. Roles
INSERT INTO roles (role_id, role_name, description) VALUES
(1, 'PUBLIC_USER', 'Registered citizen able to submit and track app ambulance requests'),
(2, 'CALL_OPERATOR', 'Hotline operator registering telephone emergency cases'),
(3, 'DISPATCHER', 'Control center dispatcher managing queue, priority and fleet assignment'),
(4, 'AMBULANCE_PERSONNEL', 'Combined ambulance driver and paramedic operational crew'),
(5, 'ADMIN', 'System administrator managing accounts, fleet, hospitals and risk investigations')
ON DUPLICATE KEY UPDATE description = VALUES(description);

-- 2. Users (BCrypt cost-12 hashes for bubt1234)
INSERT INTO users (user_id, full_name, phone, email, password_hash, role_id, account_status) VALUES
(1,  'Shaharia',                     '01700000001', 'shaharia@gmail.com',    '$2a$12$GUyqR4JMCTn5bQcVbYd8se5zVIGL.YQqVKwuOHobPi3i8F6gNxAFK', 5, 'ACTIVE'),
(2,  'Inteshar',                     '01700000002', 'inteshar@gmail.com',    '$2a$12$GUyqR4JMCTn5bQcVbYd8se5zVIGL.YQqVKwuOHobPi3i8F6gNxAFK', 3, 'ACTIVE'),
(3,  'Tariqul Islam (Dispatch 2)',   '01700000003', 'dispatcher2@gmail.com', '$2a$12$GUyqR4JMCTn5bQcVbYd8se5zVIGL.YQqVKwuOHobPi3i8F6gNxAFK', 3, 'ACTIVE'),
(4,  'Biplob',                       '01700000004', 'biplob@gmail.com',      '$2a$12$GUyqR4JMCTn5bQcVbYd8se5zVIGL.YQqVKwuOHobPi3i8F6gNxAFK', 2, 'ACTIVE'),
(5,  'Fahad',                        '01700000005', 'fahad@gmail.com',       '$2a$12$GUyqR4JMCTn5bQcVbYd8se5zVIGL.YQqVKwuOHobPi3i8F6gNxAFK', 4, 'ACTIVE'),
(6,  'Sadia Rahman (Paramedic)',     '01700000006', 'crew2@gmail.com',       '$2a$12$GUyqR4JMCTn5bQcVbYd8se5zVIGL.YQqVKwuOHobPi3i8F6gNxAFK', 4, 'ACTIVE'),
(7,  'Rafiqul Alam (Paramedic)',     '01700000007', 'crew3@gmail.com',       '$2a$12$GUyqR4JMCTn5bQcVbYd8se5zVIGL.YQqVKwuOHobPi3i8F6gNxAFK', 4, 'ACTIVE'),
(8,  'Tanvir Ahmed',                 '01811111101', 'tanvir@gmail.com',      '$2a$12$GUyqR4JMCTn5bQcVbYd8se5zVIGL.YQqVKwuOHobPi3i8F6gNxAFK', 1, 'ACTIVE'),
(9,  'Nusrat Jahan',                 '01811111102', 'nusrat@gmail.com',      '$2a$12$GUyqR4JMCTn5bQcVbYd8se5zVIGL.YQqVKwuOHobPi3i8F6gNxAFK', 1, 'ACTIVE'),
(10, 'Farhan Chowdhury',             '01811111103', 'farhan@gmail.com',      '$2a$12$GUyqR4JMCTn5bQcVbYd8se5zVIGL.YQqVKwuOHobPi3i8F6gNxAFK', 1, 'SUSPENDED'),
(11, 'Sabina Akter',                 '01811111104', 'sabina@gmail.com',      '$2a$12$GUyqR4JMCTn5bQcVbYd8se5zVIGL.YQqVKwuOHobPi3i8F6gNxAFK', 1, 'ACTIVE');

-- 3. User Profiles
INSERT INTO user_profiles (user_id, default_zone, address_line, landmark_note, emergency_contact_name, emergency_contact_phone) VALUES
(8,  'DHAKA_METRO', 'House 14, Road 6, Dhanmondi', 'Opposite LabAid Diagnostic', 'Rashed Ahmed', '01711223344'),
(9,  'MIRPUR',      'Block C, Section 10, Mirpur', 'Near Mirpur 10 Roundabout',  'Kamal Hossain', '01711223355'),
(10, 'SAVAR',       'Thana Stand Road, Savar',     'Beside Savar City Center',   'Mizanur Rahman', '01711223366'),
(11, 'MIRPUR',      'Road 3, Pallabi, Mirpur 12',  'Near Pallabi Metro Station', 'Salma Begum', '01711223377');

-- 4. Hospitals
INSERT INTO hospitals (hospital_id, hospital_name, operational_zone, address, contact_number, hospital_type, active_status) VALUES
(1, 'Dhaka Medical College Hospital',         'DHAKA_METRO', 'Secretariat Rd, Shahbagh, Dhaka 1000', '01711551650', 'GOVERNMENT', TRUE),
(2, 'Square Hospital Emergency Unit',         'DHAKA_METRO', '18/F Bir Uttam Qazi Nuruzzaman Sarak, Panthapath', '01713814440', 'PRIVATE', TRUE),
(3, 'National Heart Foundation Hospital',     'MIRPUR',      'Plot 7/2, Section 2, Mirpur, Dhaka 1216', '01711580547', 'CARDIAC_SPECIALTY', TRUE),
(4, 'Shaheed Suhrawardy Medical College',     'DHAKA_METRO', 'Sher-e-Bangla Nagar, Dhaka 1207', '01711913080', 'TRAUMA_CENTER', TRUE),
(5, 'Enam Medical College & Hospital',        'SAVAR',       '9/3 Parboti Nagar, Thana Stand, Savar', '01716358146', 'GENERAL', TRUE);

-- 5. Ambulance Personnel
INSERT INTO ambulance_personnel (personnel_id, user_id, employee_code, contact_number, qualification_level, employment_status) VALUES
(1, 5, 'EMP-AMB-101', '01700000005', 'CRITICAL_CARE', 'ACTIVE'),
(2, 6, 'EMP-AMB-102', '01700000006', 'PARAMEDIC',     'ACTIVE'),
(3, 7, 'EMP-AMB-103', '01700000007', 'PARAMEDIC',     'ACTIVE');

-- 6. Ambulances
INSERT INTO ambulances (ambulance_id, registration_number, ambulance_type, operational_zone, operational_status, assigned_personnel_id, notes, active_status) VALUES
(1, 'DM-AMB-01', 'ICU_CARDIAC',            'DHAKA_METRO', 'AVAILABLE',            1, 'Ventilator, defibrillator, oxygen bank', TRUE),
(2, 'DM-AMB-02', 'ADVANCED_LIFE_SUPPORT',  'DHAKA_METRO', 'EN_ROUTE',             2, 'Trauma & ALS kit equipped', TRUE),
(3, 'MP-AMB-03', 'BASIC_LIFE_SUPPORT',     'MIRPUR',      'AVAILABLE',            3, 'Mirpur Sector 10 rapid response unit', TRUE),
(4, 'SV-AMB-04', 'ADVANCED_LIFE_SUPPORT',  'SAVAR',       'AVAILABLE',            NULL, 'Savar highway trauma standby unit', TRUE),
(5, 'DM-AMB-05', 'PATIENT_TRANSPORT',      'DHAKA_METRO', 'OUT_OF_SERVICE',       NULL, 'Scheduled brake inspection', TRUE);

-- 7. Account Risk States
INSERT INTO account_risk (user_id, risk_level, confirmed_misuse_count, review_status, last_reviewed_by, restriction_reason) VALUES
(8,  'GREEN',     0, 'NONE',           NULL, NULL),
(9,  'RED',       3, 'RESOLVED',       1,    'Three confirmed non-emergency misuse incidents within 30 days; dispatchers see warning banner.'),
(10, 'SUSPENDED', 4, 'RESOLVED',       1,    'App privileges suspended after repeated false dispatches. Telephone hotline remains open.'),
(11, 'YELLOW',    0, 'PENDING_REVIEW', NULL, 'Flagged for operator review due to inconsistent caller information.');

-- 8. Sample Emergency Cases (APP + PHONE in shared queue)
INSERT INTO emergency_cases (
    case_id, case_code, requester_user_id, operator_user_id, source_type,
    caller_name, caller_phone, patient_name, patient_age, requested_for_other,
    emergency_category, condition_description, severity_level, operational_zone,
    location, landmark, case_status, destination_hospital_id, suspicious_flagged, suspicious_flag_reason
) VALUES
(1, 'ERS-2026-00001', 8, NULL, 'APP',
 'Tanvir Ahmed', '01811111101', 'Abdul Malek', 64, TRUE,
 'CARDIAC', 'Severe chest pain radiating to left arm and shortness of breath.', 5, 'DHAKA_METRO',
 'House 14, Road 6, Dhanmondi', 'Opposite LabAid Diagnostic', 'SUBMITTED', NULL, FALSE, NULL),

(2, 'ERS-2026-00002', NULL, 4, 'PHONE',
 'Traffic Constable Hasan', '01922334455', 'Unknown Rider', 29, TRUE,
 'TRAUMA_ACCIDENT', 'Motorcycle collision on highway, active leg bleeding, conscious.', 4, 'SAVAR',
 'Dhaka-Aricha Highway, Hemayetpur Bus Stand', 'Near Hemayetpur Overbridge', 'UNDER_REVIEW', NULL, FALSE, NULL),

(3, 'ERS-2026-00003', 9, NULL, 'APP',
 'Nusrat Jahan', '01811111102', 'Nusrat Jahan', 31, FALSE,
 'RESPIRATORY', 'Acute asthma attack, difficulty speaking full sentences.', 4, 'MIRPUR',
 'Block C, Section 10, Mirpur', 'Near Mirpur 10 Metro Pillar 256', 'SUBMITTED', NULL, FALSE, NULL),

(4, 'ERS-2026-00004', NULL, 4, 'PHONE',
 'Shamima Begum', '01677889900', 'Karim Mia', 58, TRUE,
 'STROKE_NEURO', 'Sudden facial droop and slurred speech started 20 minutes ago.', 5, 'DHAKA_METRO',
 '42 Green Road, Kalabagan', 'Opposite Comfort Hospital Gate', 'EN_ROUTE', 2, FALSE, NULL),

(5, 'ERS-2026-00005', 11, NULL, 'APP',
 'Sabina Akter', '01811111104', 'Sabina Akter', 26, FALSE,
 'GENERAL_MEDICAL', 'High fever and dizziness reported.', 2, 'MIRPUR',
 'Road 3, Pallabi, Mirpur 12', 'Near Pallabi Metro Station', 'UNAVAILABLE', NULL, TRUE, 'Caller refused to confirm patient address details on callback'),

(6, 'ERS-2026-00006', 8, NULL, 'APP',
 'Tanvir Ahmed', '01811111101', 'Tanvir Ahmed', 34, FALSE,
 'GENERAL_MEDICAL', 'Minor laceration requiring outpatient dressing.', 1, 'DHAKA_METRO',
 'Road 9A, Dhanmondi', 'Near Ibn Sina Diagnostic', 'COMPLETED', 1, FALSE, NULL);

-- 9. Case Status History
INSERT INTO case_status_history (case_id, from_status, to_status, from_severity, to_severity, changed_by_user_id, change_note) VALUES
(1, NULL, 'SUBMITTED', NULL, 5, 8, 'App request created'),
(2, NULL, 'SUBMITTED', NULL, 4, 4, 'Telephone emergency registered'),
(2, 'SUBMITTED', 'UNDER_REVIEW', 4, 4, 2, 'Dispatcher opened triage review'),
(3, NULL, 'SUBMITTED', NULL, 4, 9, 'App request created'),
(4, NULL, 'SUBMITTED', NULL, 5, 4, 'Telephone emergency registered'),
(4, 'SUBMITTED', 'AMBULANCE_ASSIGNED', 5, 5, 2, 'Assigned DM-AMB-02 (ALS)'),
(4, 'AMBULANCE_ASSIGNED', 'EN_ROUTE', 5, 5, 6, 'Crew departed base toward Green Road'),
(5, NULL, 'SUBMITTED', NULL, 2, 11, 'App request created'),
(5, 'SUBMITTED', 'UNDER_REVIEW', 2, 2, 2, 'Under review'),
(5, 'UNDER_REVIEW', 'UNAVAILABLE', 2, 2, 2, 'No BLS vehicle free in Mirpur at request time'),
(6, NULL, 'SUBMITTED', NULL, 1, 8, 'App request created'),
(6, 'SUBMITTED', 'COMPLETED', 1, 1, 2, 'Historical completed transport');

-- 10. Active & Historical Ambulance Assignments
INSERT INTO ambulance_assignments (
    assignment_id, case_id, ambulance_id, dispatcher_id, personnel_id, destination_hospital_id,
    assigned_at, acknowledged_at, released_at, assignment_status, release_reason
) VALUES
(1, 4, 2, 2, 2, 2, NOW() - INTERVAL 8 MINUTE, NOW() - INTERVAL 7 MINUTE, NULL, 'EN_ROUTE', NULL),
(2, 6, 1, 2, 1, 1, NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 2 DAY, NOW() - INTERVAL 2 DAY + INTERVAL 45 MINUTE, 'COMPLETED', 'Transport completed');

INSERT INTO assignment_status_history (assignment_id, from_status, to_status, changed_by_user_id, notes) VALUES
(1, NULL, 'ASSIGNED', 2, 'Dispatched DM-AMB-02 for critical stroke case'),
(1, 'ASSIGNED', 'ACKNOWLEDGED', 6, 'Crew acknowledged dispatch'),
(1, 'ACKNOWLEDGED', 'EN_ROUTE', 6, 'Departed Panthapath station'),
(2, NULL, 'ASSIGNED', 2, 'Historical dispatch'),
(2, 'HOSPITAL_ARRIVAL', 'COMPLETED', 2, 'Case closed cleanly');

-- 11. Misuse Records
INSERT INTO misuse_records (user_id, case_id, reported_by_user_id, reason, evidence_notes, reviewed_by, decision, review_date) VALUES
(9, NULL, 2, 'False emergency call', 'Crew arrived at location; caller admitted testing app response.', 1, 'CONFIRMED_MISUSE', NOW() - INTERVAL 20 DAY),
(9, NULL, 2, 'Repeated prank request', 'Confirmed duplicate hoax coordinates in Mirpur Sec 10.', 1, 'CONFIRMED_MISUSE', NOW() - INTERVAL 12 DAY),
(9, NULL, 4, 'Abusive hotline behavior', 'Confirmed non-emergency prank request; Red warning active.', 1, 'CONFIRMED_MISUSE', NOW() - INTERVAL 5 DAY),
(10, NULL, 2, 'Repeated fake requests after warning', 'Four confirmed prank dispatches diverting ALS ambulance.', 1, 'SUSPEND_APP', NOW() - INTERVAL 3 DAY),
(11, 5, 4, 'Unverified address on callback', 'Pending administrator investigation.', NULL, 'PENDING', NULL);

-- 12. Initial Audit Logs
INSERT INTO audit_logs (actor_user_id, action_type, entity_type, entity_id, old_value, new_value, details) VALUES
(1, 'SYSTEM_SEED', 'DATABASE', NULL, NULL, 'INITIALIZED', 'Seeded Dhaka Control Center operational baseline'),
(1, 'RISK_DECISION', 'USER', 10, 'RED', 'SUSPENDED', 'App request privileges suspended following repeated confirmed misuse');
