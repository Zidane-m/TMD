CREATE DATABASE IF NOT EXISTS dbecowarrior;
USE dbecowarrior;

CREATE TABLE IF NOT EXISTS tachievement (
    username VARCHAR(50) NOT NULL,
    destroyer INT NOT NULL DEFAULT 0,
    fire INT NOT NULL DEFAULT 0,
    achievement INT NOT NULL DEFAULT 0
);

-- Data awal agar tabel langsung terisi tanpa bergantung pada PRIMARY KEY
INSERT INTO tachievement (username, destroyer, fire, achievement)
SELECT 'SaveTheTree', 10, 30, 550
WHERE NOT EXISTS (SELECT 1 FROM tachievement WHERE username = 'SaveTheTree');

INSERT INTO tachievement (username, destroyer, fire, achievement)
SELECT 'SaveTheCountry', 8, 10, 300
WHERE NOT EXISTS (SELECT 1 FROM tachievement WHERE username = 'SaveTheCountry');

INSERT INTO tachievement (username, destroyer, fire, achievement)
SELECT 'SaveTheEcosystem', 4, 15, 250
WHERE NOT EXISTS (SELECT 1 FROM tachievement WHERE username = 'SaveTheEcosystem');
