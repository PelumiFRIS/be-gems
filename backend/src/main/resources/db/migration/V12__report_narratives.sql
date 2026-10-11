-- Staff rewrites of the generated narrative sections of a Board Evaluation Report (memo: editable report narratives).
CREATE TABLE report_narratives (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations (id),
    evaluation_id UUID NOT NULL REFERENCES evaluations (id) ON DELETE CASCADE,
    section VARCHAR(40) NOT NULL,
    text TEXT NOT NULL,
    updated_by_name VARCHAR(255) NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    UNIQUE (evaluation_id, section)
);
