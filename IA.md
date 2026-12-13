# Utilisation de l’IA dans le TP 4

## Test 3 — Routage intelligent

Codex a aidé à écrire `TestRoutage`, à décrire les deux supports et à relier
`LanguageModelQueryRouter` à l’assistant via `DefaultRetrievalAugmentor`.
Chaque PDF possède son propre index. La trace `Routage` indique quel index
a été consulté et combien de passages ont été retenus.

Pour reproduire le test, placer les deux supports dans `src/main/resources`.
Ils sont conservés localement et exclus de Git.

| Choix du routeur | Fichier attendu | Support |
| --- | --- | --- |
| 1 | `ml.pdf` | Cours d’intelligence artificielle du TP 2 |
| 2 | `sql.pdf` | Cours de bases de données `SQL_3IIR_2024_2025.pdf` |
