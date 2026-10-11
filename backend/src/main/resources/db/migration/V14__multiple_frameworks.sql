-- Organisations choose which framework their new evaluations use; NULL means the default (NCCG 2018).
-- Existing evaluations keep the framework they were created with.
ALTER TABLE frameworks ADD COLUMN description TEXT;
ALTER TABLE frameworks ADD COLUMN is_draft BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE organizations ADD COLUMN framework_id UUID REFERENCES frameworks (id);

UPDATE frameworks SET description = 'The Financial Reporting Council of Nigeria''s code for all companies. '
        || 'The BE-GEMS default framework.'
WHERE code = 'NCCG_2018';

-- CBN Corporate Governance Guidelines 2023 (banks). Draft content pending FRIS review: same 18 dimensions
-- as NCCG 2018 so scoring, BGEI and reports work unchanged, re-weighted towards risk, compliance, audit and
-- technology, with a banking-specific Board questionnaire.
INSERT INTO frameworks (id, code, name, version, effective_date, is_active, description, is_draft) VALUES
('10000000-0000-0000-0000-000000000002', 'CBN_2023', 'CBN Corporate Governance Guidelines', '2023', '2023-08-01',
 true, 'Central Bank of Nigeria guidelines for commercial, merchant, non-interest and payment service banks. '
        || 'Draft question set pending review by First Registrars.', true);

INSERT INTO dimensions (id, framework_id, code, name, display_order, default_weight_pct, bgei_category) VALUES
('21000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000002', 'BOARD_COMPOSITION', 'Board Composition', 1, 5.00, 'Board Composition'),
('21000000-0000-0000-0000-000000000002', '10000000-0000-0000-0000-000000000002', 'BOARD_STRUCTURE', 'Board Structure', 2, 5.00, 'Board Composition'),
('21000000-0000-0000-0000-000000000003', '10000000-0000-0000-0000-000000000002', 'BOARD_LEADERSHIP', 'Board Leadership', 3, 8.00, 'Board Leadership'),
('21000000-0000-0000-0000-000000000004', '10000000-0000-0000-0000-000000000002', 'STRATEGY', 'Strategy', 4, 11.00, 'Strategy'),
('21000000-0000-0000-0000-000000000005', '10000000-0000-0000-0000-000000000002', 'RISK_MANAGEMENT', 'Risk Management', 5, 17.00, 'Risk'),
('21000000-0000-0000-0000-000000000006', '10000000-0000-0000-0000-000000000002', 'FINANCIAL_OVERSIGHT', 'Financial Oversight', 6, 5.00, 'Financial Oversight'),
('21000000-0000-0000-0000-000000000007', '10000000-0000-0000-0000-000000000002', 'AUDIT_INTERNAL_CONTROLS', 'Audit & Internal Controls', 7, 7.00, 'Financial Oversight'),
('21000000-0000-0000-0000-000000000008', '10000000-0000-0000-0000-000000000002', 'COMPLIANCE', 'Compliance', 8, 7.00, 'Compliance'),
('21000000-0000-0000-0000-000000000009', '10000000-0000-0000-0000-000000000002', 'BOARD_MEETINGS', 'Board Meetings', 9, 2.50, 'Board Dynamics'),
('21000000-0000-0000-0000-000000000010', '10000000-0000-0000-0000-000000000002', 'BOARD_INFORMATION', 'Board Information', 10, 2.50, 'Board Dynamics'),
('21000000-0000-0000-0000-000000000011', '10000000-0000-0000-0000-000000000002', 'BOARD_DYNAMICS', 'Board Dynamics', 11, 2.00, 'Board Dynamics'),
('21000000-0000-0000-0000-000000000012', '10000000-0000-0000-0000-000000000002', 'DIRECTOR_PERFORMANCE', 'Director Performance', 12, 2.00, 'Board Dynamics'),
('21000000-0000-0000-0000-000000000013', '10000000-0000-0000-0000-000000000002', 'COMMITTEES', 'Committees', 13, 8.00, 'Committees'),
('21000000-0000-0000-0000-000000000014', '10000000-0000-0000-0000-000000000002', 'ETHICS_CULTURE', 'Ethics & Culture', 14, 4.00, 'Compliance'),
('21000000-0000-0000-0000-000000000015', '10000000-0000-0000-0000-000000000002', 'SUCCESSION_PLANNING', 'Succession Planning', 15, 4.00, 'Succession'),
('21000000-0000-0000-0000-000000000016', '10000000-0000-0000-0000-000000000002', 'STAKEHOLDER_MANAGEMENT', 'Stakeholder Management', 16, 3.00, 'Compliance'),
('21000000-0000-0000-0000-000000000017', '10000000-0000-0000-0000-000000000002', 'TECHNOLOGY_CYBER_OVERSIGHT', 'Technology & Cyber Oversight', 17, 4.00, 'ESG/Technology'),
('21000000-0000-0000-0000-000000000018', '10000000-0000-0000-0000-000000000002', 'ESG_SUSTAINABILITY', 'ESG/Sustainability', 18, 3.00, 'ESG/Technology');

INSERT INTO questions (id, framework_id, dimension_id, evaluation_type, text, response_type, display_order, is_mandatory) VALUES
('31000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000001', 'BOARD', 'The Board''s size and composition meet the CBN Guidelines for a bank of our licence category.', 'RATING_1_5', 1, true),
('31000000-0000-0000-0000-000000000002', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000001', 'BOARD', 'The Board has the banking, risk, finance and technology expertise the bank needs.', 'RATING_1_5', 2, true),
('31000000-0000-0000-0000-000000000003', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000001', 'BOARD', 'Non-executive directors are in the majority and the required number of independent non-executive directors are in place.', 'RATING_1_5', 3, true),
('31000000-0000-0000-0000-000000000004', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000002', 'BOARD', 'Directors'' tenures are within the limits set by the CBN Guidelines.', 'RATING_1_5', 1, true),
('31000000-0000-0000-0000-000000000005', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000002', 'BOARD', 'Appointments to the Board receive CBN approval before directors take up their roles.', 'RATING_1_5', 2, true),
('31000000-0000-0000-0000-000000000006', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000003', 'BOARD', 'The roles of Chairman and Managing Director/CEO are separate and clearly defined.', 'RATING_1_5', 1, true),
('31000000-0000-0000-0000-000000000007', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000003', 'BOARD', 'The Chairman leads the Board effectively and encourages contributions from all directors.', 'RATING_1_5', 2, true),
('31000000-0000-0000-0000-000000000008', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000003', 'BOARD', 'The Board holds executive management to account for the bank''s performance.', 'RATING_1_5', 3, true),
('31000000-0000-0000-0000-000000000009', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000004', 'BOARD', 'The Board approves the bank''s strategy and monitors its execution against agreed targets.', 'RATING_1_5', 1, true),
('31000000-0000-0000-0000-000000000010', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000004', 'BOARD', 'Strategy is consistent with the Board-approved risk appetite and capital plan.', 'RATING_1_5', 2, true),
('31000000-0000-0000-0000-000000000011', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000004', 'BOARD', 'The Board considers the impact of the macroeconomic and regulatory environment on the bank''s strategy.', 'RATING_1_5', 3, true),
('31000000-0000-0000-0000-000000000012', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000005', 'BOARD', 'The Board has approved a risk management framework and risk appetite statement covering all material risks.', 'RATING_1_5', 1, true),
('31000000-0000-0000-0000-000000000013', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000005', 'BOARD', 'The Board receives timely reports on credit, market, liquidity and operational risk exposures against limits.', 'RATING_1_5', 2, true),
('31000000-0000-0000-0000-000000000014', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000005', 'BOARD', 'Credit approvals above management limits, and insider-related credits, receive appropriate Board scrutiny.', 'RATING_1_5', 3, true),
('31000000-0000-0000-0000-000000000015', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000005', 'BOARD', 'The Chief Risk Officer has sufficient independence and direct access to the Board.', 'RATING_1_5', 4, true),
('31000000-0000-0000-0000-000000000016', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000006', 'BOARD', 'The Board reviews financial performance, capital adequacy and liquidity ratios regularly.', 'RATING_1_5', 1, true),
('31000000-0000-0000-0000-000000000017', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000006', 'BOARD', 'The Board is satisfied that the financial statements present a true and fair view.', 'RATING_1_5', 2, true),
('31000000-0000-0000-0000-000000000018', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000007', 'BOARD', 'The internal audit function is independent and reports functionally to the Board Audit Committee.', 'RATING_1_5', 1, true),
('31000000-0000-0000-0000-000000000019', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000007', 'BOARD', 'Findings from internal audit, external audit and CBN examinations are tracked to resolution.', 'RATING_1_5', 2, true),
('31000000-0000-0000-0000-000000000020', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000008', 'BOARD', 'The Board oversees compliance with CBN regulations, including prudential guidelines and returns.', 'RATING_1_5', 1, true),
('31000000-0000-0000-0000-000000000021', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000008', 'BOARD', 'The Board monitors the effectiveness of the bank''s AML/CFT programme.', 'RATING_1_5', 2, true),
('31000000-0000-0000-0000-000000000022', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000008', 'BOARD', 'The Chief Compliance Officer reports to the Board on compliance matters and regulatory sanctions.', 'RATING_1_5', 3, true),
('31000000-0000-0000-0000-000000000023', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000009', 'BOARD', 'The Board meets with the frequency the CBN Guidelines require, and attendance is satisfactory.', 'RATING_1_5', 1, true),
('31000000-0000-0000-0000-000000000024', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000009', 'BOARD', 'Board meetings are well run, with enough time given to strategic and risk matters.', 'RATING_1_5', 2, true),
('31000000-0000-0000-0000-000000000025', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000010', 'BOARD', 'Board papers are clear, complete and circulated in good time before meetings.', 'RATING_1_5', 1, true),
('31000000-0000-0000-0000-000000000026', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000010', 'BOARD', 'Directors have access to management and independent professional advice when needed.', 'RATING_1_5', 2, true),
('31000000-0000-0000-0000-000000000027', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000011', 'BOARD', 'Board discussions are open and constructive, and dissenting views are recorded.', 'RATING_1_5', 1, true),
('31000000-0000-0000-0000-000000000028', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000011', 'BOARD', 'Independent directors exercise objective judgement free from management or shareholder influence.', 'RATING_1_5', 2, true),
('31000000-0000-0000-0000-000000000029', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000012', 'BOARD', 'Directors prepare for and contribute effectively to Board and committee meetings.', 'RATING_1_5', 1, true),
('31000000-0000-0000-0000-000000000030', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000012', 'BOARD', 'Directors complete the training required by the CBN Guidelines and keep their knowledge current.', 'RATING_1_5', 2, true),
('31000000-0000-0000-0000-000000000031', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000013', 'BOARD', 'The Board has the committees the CBN Guidelines require, including Risk Management, Audit, Governance and Nominations, and Credit.', 'RATING_1_5', 1, true),
('31000000-0000-0000-0000-000000000032', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000013', 'BOARD', 'Committee membership and chairmanship meet the independence requirements of the CBN Guidelines.', 'RATING_1_5', 2, true),
('31000000-0000-0000-0000-000000000033', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000013', 'BOARD', 'Committees report regularly and effectively to the full Board.', 'RATING_1_5', 3, true),
('31000000-0000-0000-0000-000000000034', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000014', 'BOARD', 'The Board sets the tone at the top through a code of conduct that it follows itself.', 'RATING_1_5', 1, true),
('31000000-0000-0000-0000-000000000035', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000014', 'BOARD', 'Related-party transactions and conflicts of interest are disclosed and managed in line with the CBN Guidelines.', 'RATING_1_5', 2, true),
('31000000-0000-0000-0000-000000000036', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000014', 'BOARD', 'The whistleblowing policy is effective, and the Board receives reports on whistleblowing cases.', 'RATING_1_5', 3, true),
('31000000-0000-0000-0000-000000000037', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000015', 'BOARD', 'There is a Board-approved succession plan for the Board, the Managing Director/CEO and other key management.', 'RATING_1_5', 1, true),
('31000000-0000-0000-0000-000000000038', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000015', 'BOARD', 'Director appointments follow a formal, transparent process led by the Governance and Nominations Committee.', 'RATING_1_5', 2, true),
('31000000-0000-0000-0000-000000000039', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000016', 'BOARD', 'The Board oversees customer protection and fair treatment of customers.', 'RATING_1_5', 1, true),
('31000000-0000-0000-0000-000000000040', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000016', 'BOARD', 'The Board ensures timely and accurate disclosure to shareholders, regulators and other stakeholders.', 'RATING_1_5', 2, true),
('31000000-0000-0000-0000-000000000041', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000017', 'BOARD', 'The Board oversees IT governance, cybersecurity and the bank''s readiness to recover from incidents.', 'RATING_1_5', 1, true),
('31000000-0000-0000-0000-000000000042', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000017', 'BOARD', 'The Board understands the risks of the bank''s digital channels and third-party technology providers.', 'RATING_1_5', 2, true),
('31000000-0000-0000-0000-000000000043', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000018', 'BOARD', 'The Board oversees the bank''s application of the Nigerian Sustainable Banking Principles.', 'RATING_1_5', 1, true),
('31000000-0000-0000-0000-000000000044', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000018', 'BOARD', 'Environmental and social risks are considered in lending and investment decisions.', 'RATING_1_5', 2, true),
('31000000-0000-0000-0000-000000000045', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000003', 'BOARD', 'What are the Board''s most significant strengths?', 'NARRATIVE', 98, false),
('31000000-0000-0000-0000-000000000046', '10000000-0000-0000-0000-000000000002', '21000000-0000-0000-0000-000000000003', 'BOARD', 'What should the Board improve to strengthen governance of the bank?', 'NARRATIVE', 99, false);

-- The peer, committee and Chairman questionnaires are the same as NCCG 2018's, mapped onto the matching
-- CBN dimension. Ids are derived from the source question so every environment gets the same ids.
INSERT INTO questions (id, framework_id, dimension_id, evaluation_type, text, response_type, display_order, is_mandatory)
SELECT md5('CBN_2023:' || q.id::text)::uuid, '10000000-0000-0000-0000-000000000002', cbn.id, q.evaluation_type,
       q.text, q.response_type, q.display_order, q.is_mandatory
FROM questions q
JOIN dimensions nccg ON nccg.id = q.dimension_id
JOIN dimensions cbn ON cbn.code = nccg.code AND cbn.framework_id = '10000000-0000-0000-0000-000000000002'
WHERE q.framework_id = '10000000-0000-0000-0000-000000000001' AND q.evaluation_type <> 'BOARD';
