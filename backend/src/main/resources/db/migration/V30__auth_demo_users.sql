-- un compte par persona pour la démo, tous avec le mot de passe refuge
INSERT INTO users (username, password, role) VALUES
    ('camille', '$2a$10$PzfNT0tm9fW2rAGwAV7ltuq0.7WQ.yX/g.DiocItaBylXxRh3HUEi', 'SOIGNEUR'),
    ('martin', '$2a$10$q5Z1z5wNI20kWwnnGwf08ehyvQNtiy9jnxGBRWlVrGSfDv9UUsvWK', 'VETERINAIRE'),
    ('claire', '$2a$10$NLF1yEk6PWjt0OaTe2Tgp.O744Qf/rY188w227PgSwDxOk2cKYe8G', 'DIRECTION')
ON CONFLICT (username) DO NOTHING;
