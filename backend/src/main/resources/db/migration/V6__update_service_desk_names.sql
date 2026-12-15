-- Update only the original seeded display names. Keep IDs and routing codes unchanged.
UPDATE authority SET name = 'Roads Service Desk'
WHERE code = 'demo_roads' AND name = 'Demo Roads Service Desk';
UPDATE authority SET name = 'Water Service Desk'
WHERE code = 'demo_water' AND name = 'Demo Water Service Desk';
UPDATE authority SET name = 'Electricity Service Desk'
WHERE code = 'demo_electricity' AND name = 'Demo Electricity Service Desk';
