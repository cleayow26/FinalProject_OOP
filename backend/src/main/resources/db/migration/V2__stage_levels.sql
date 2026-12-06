-- The client submits runs under its stage ids; without these rows the
-- backend answers 404 "Unknown level" for every stage.
INSERT INTO levels (name) VALUES ('stage-1'), ('stage-2'), ('stage-3')
ON CONFLICT (name) DO NOTHING;
