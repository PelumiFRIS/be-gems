-- Additional evaluation types: Committee evaluations (subject: a board committee) and Chairman evaluations
-- (subject: the board's Chairman, stored as subject_director_id). Each has its own questionnaire, mapped onto the
-- existing NCCG 2018 dimensions so scores and maturity levels read the same way as the Board evaluation.
ALTER TABLE evaluations ADD COLUMN subject_committee_id UUID REFERENCES committees (id);

-- ================= Committee questionnaire (evaluation_type = COMMITTEE) =================
INSERT INTO questions (id, framework_id, dimension_id, evaluation_type, text, response_type, display_order, is_mandatory) VALUES
('30000000-0000-0000-0000-000000000087', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000013', 'COMMITTEE', 'The committee''s terms of reference are clear and reviewed regularly.', 'RATING_1_5', 1, true),
('30000000-0000-0000-0000-000000000088', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000013', 'COMMITTEE', 'The committee has the right mix of skills, experience and independence.', 'RATING_1_5', 2, true),
('30000000-0000-0000-0000-000000000089', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000013', 'COMMITTEE', 'The committee meets often enough to discharge its mandate.', 'RATING_1_5', 3, true),
('30000000-0000-0000-0000-000000000090', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000013', 'COMMITTEE', 'The committee chair leads meetings effectively and encourages challenge.', 'RATING_1_5', 4, true),
('30000000-0000-0000-0000-000000000091', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000013', 'COMMITTEE', 'Members prepare thoroughly and contribute constructively.', 'RATING_1_5', 5, true),
('30000000-0000-0000-0000-000000000092', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000013', 'COMMITTEE', 'The committee reports clearly and promptly to the Board.', 'RATING_1_5', 6, true),
('30000000-0000-0000-0000-000000000093', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000013', 'COMMITTEE', 'The Board acts on the committee''s recommendations.', 'RATING_1_5', 7, true),
('30000000-0000-0000-0000-000000000094', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000010', 'COMMITTEE', 'Committee papers are timely, concise and decision-focused.', 'RATING_1_5', 8, true),
('30000000-0000-0000-0000-000000000095', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000010', 'COMMITTEE', 'Management gives the committee the information it needs.', 'RATING_1_5', 9, true),
('30000000-0000-0000-0000-000000000096', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000005', 'COMMITTEE', 'The committee has adequate oversight of the risks within its remit.', 'RATING_1_5', 10, true),
('30000000-0000-0000-0000-000000000097', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000008', 'COMMITTEE', 'The committee monitors compliance with the laws, regulations and codes relevant to its mandate.', 'RATING_1_5', 11, true),
('30000000-0000-0000-0000-000000000098', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000013', 'COMMITTEE', 'What does the committee do particularly well?', 'NARRATIVE', 12, false),
('30000000-0000-0000-0000-000000000099', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000013', 'COMMITTEE', 'What should the committee improve over the next year?', 'NARRATIVE', 13, false);

-- ================= Chairman questionnaire (evaluation_type = CHAIRMAN) =================
INSERT INTO questions (id, framework_id, dimension_id, evaluation_type, text, response_type, display_order, is_mandatory) VALUES
('30000000-0000-0000-0000-000000000100', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000003', 'CHAIRMAN', 'Leads the Board effectively and sets a clear agenda.', 'RATING_1_5', 1, true),
('30000000-0000-0000-0000-000000000101', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000003', 'CHAIRMAN', 'Encourages open debate and constructive challenge from every director.', 'RATING_1_5', 2, true),
('30000000-0000-0000-0000-000000000102', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000003', 'CHAIRMAN', 'Keeps the Board focused on strategy and the principal risks.', 'RATING_1_5', 3, true),
('30000000-0000-0000-0000-000000000103', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000003', 'CHAIRMAN', 'Maintains an effective, appropriately independent relationship with the CEO.', 'RATING_1_5', 4, true),
('30000000-0000-0000-0000-000000000104', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000003', 'CHAIRMAN', 'Ensures decisions are clearly reached and recorded.', 'RATING_1_5', 5, true),
('30000000-0000-0000-0000-000000000105', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000009', 'CHAIRMAN', 'Runs meetings efficiently, allowing enough time for the key issues.', 'RATING_1_5', 6, true),
('30000000-0000-0000-0000-000000000106', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000010', 'CHAIRMAN', 'Ensures directors receive accurate, timely and clear information.', 'RATING_1_5', 7, true),
('30000000-0000-0000-0000-000000000107', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000011', 'CHAIRMAN', 'Promotes a culture of openness, trust and mutual respect.', 'RATING_1_5', 8, true),
('30000000-0000-0000-0000-000000000108', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000011', 'CHAIRMAN', 'Addresses conflict or underperformance on the Board constructively.', 'RATING_1_5', 9, true),
('30000000-0000-0000-0000-000000000109', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000012', 'CHAIRMAN', 'Supports director induction, development and performance evaluation.', 'RATING_1_5', 10, true),
('30000000-0000-0000-0000-000000000110', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000015', 'CHAIRMAN', 'Gives proper attention to Board and senior leadership succession.', 'RATING_1_5', 11, true),
('30000000-0000-0000-0000-000000000111', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000016', 'CHAIRMAN', 'Represents the Board effectively with shareholders and other stakeholders.', 'RATING_1_5', 12, true),
('30000000-0000-0000-0000-000000000112', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000014', 'CHAIRMAN', 'Sets high standards of integrity and governance.', 'RATING_1_5', 13, true),
('30000000-0000-0000-0000-000000000113', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000003', 'CHAIRMAN', 'What are the Chairman''s main strengths?', 'NARRATIVE', 14, false),
('30000000-0000-0000-0000-000000000114', '10000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000003', 'CHAIRMAN', 'What could the Chairman do differently or better?', 'NARRATIVE', 15, false);
