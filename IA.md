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

## Test 4 — Quand consulter le cours ?

Codex a aidé à écrire la classe interne `RouteurPasDeRag` et son `PromptTemplate`.
Le routeur demande à Gemini de classer chaque message. Seule la décision « non »
désactive la recherche. Les tests 3 et 4 partagent la classe `IndexationPdf`.

Pour vérifier les deux chemins, lancer `TestPasDeRag` et saisir « Bonjour »,
puis « Comment fonctionne le perceptron de Rosenblatt ? ». La trace
`Routage vers ml.pdf` doit apparaître uniquement pour la seconde question.

## Test 5 — RAG et recherche Web

Codex a aidé à intégrer Tavily et à écrire le prompt de routage. Pour lancer
`TestAvecWeb`, définir `GEMINI_KEY` et `TAVILY_API_KEY` dans l’environnement.
Le mode `--defaut` utilise `DefaultQueryRouter` et consulte systématiquement
les deux sources. Sans argument, Gemini choisit les sources avant la recherche.

| Question à essayer | Choix attendu |
| --- | --- |
| Comment le cours explique-t-il le perceptron de Rosenblatt ? | 1 — PDF |
| Quelle est la population actuelle de Casablanca ? | 2 — Web |
| Compare les transformeurs présentés dans le cours à un modèle publié cette année. | 1,2 — PDF et Web |

Les traces `Routage vers ml.pdf` et `Routage vers le Web` indiquent les sources
consultées pour chaque question. L’indexation du PDF au démarrage est commune
aux deux modes. Les questions routées vers le Web sont envoyées à Tavily.
