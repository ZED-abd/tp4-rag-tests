# TP 4 — Utilisation de Codex · Tests console

Les numéros suivent l’ordre des messages de la conversation. Les fiches 09 à 14 concernent les deux projets et figurent dans les deux dépôts. Les prompts reprennent les messages d’origine avec les retours à la ligne normalisés. Les réponses sont des extraits des échanges, y compris des comptes rendus intermédiaires.

**Relecture personnelle.** Les passages « Ce que j’ai appris » sont des propositions de Codex à la première personne. Ils restent à confronter à ce que j’ai réellement compris. Les essais du TP 4 ont utilisé les PDF locaux, avec Gemini et Tavily simulés pour les appels externes.

## 01 — Créer le RAG naïf

**Problème rencontré**

Mettre en place un projet console qui interroge un cours en PDF.

**Raison de l’utilisation de l’IA**

Retrouver les versions du TP 2 et relier les étapes de l’indexation à la conversation.

**Prompt utilisé**

~~~~text
Tu es un étudiant en 4ème année qui fait le TP 4 RAG avec LangChain4j et Gemini.

Crée un projet Maven Java classique (pas Jakarta EE) avec :
- groupId : ma.emsi.rag
- artifactId : tp4-rag
- package de base : ma.emsi.rag

Ajoute les dépendances LangChain4j nécessaires (sans easy-rag) en utilisant la même version que celle vue en TP 2.

Crée :
1. L’interface Assistant avec une seule méthode String chat(String userMessage)
2. La classe RagNaif avec une méthode main qui fait un RAG naïf complet :

Phase 1 (ingestion) :
- Charger le PDF du support de cours (placé dans src/main/resources) avec ClassPathDocumentLoader + ApacheTikaDocumentParser
- Découper avec DocumentSplitters.recursive (max 300 tokens, overlap 30)
- Créer un EmbeddingModel (celui recommandé dans le cours)
- Générer les embeddings avec embedAll
- Stocker dans un InMemoryEmbeddingStore avec addAll

Phase 2 (récupération) :
- Créer un EmbeddingStoreContentRetriever (maxResults = 2, minScore = 0.5)
- Mémoire de 10 messages
- Assistant avec AiServices + contentRetriever
- Boucle pour poser plusieurs questions sans recompiler (comme dans le TP 2)

Ajoute un commentaire en haut de la classe expliquant que c’est le RAG naïf décomposé.

Fais un commit avec le message : "Test 1 - RAG naïf décomposé"
~~~~

**Réponse de l’IA**

> **Vérification réussie** — compilation Maven et indexation de 70 segments. Les réponses Gemini restent à tester.

**Ce que j’ai appris**

Je peux poser plusieurs questions sans redécouper le PDF. Les 70 morceaux sont déjà indexés en mémoire. Pour chaque question, le programme compare son vecteur à ceux des morceaux et en retient au plus deux.

## 02 — Lire le prompt augmenté

**Problème rencontré**

Repérer ce qui a été ajouté à la question avant l’appel à Gemini.

**Raison de l’utilisation de l’IA**

Activer les traces du modèle et identifier la séparation entre la question et les extraits.

**Prompt utilisé**

~~~~text
Dans le projet existant, active le logging détaillé des appels au modèle Gemini (comme dans le TP 2).

Modifie RagNaif pour activer le logging.

Après exécution, je veux pouvoir voir clairement dans les logs le template qui sépare la question de l’utilisateur des documents récupérés.

Ajoute un commentaire dans le code indiquant où regarder dans les logs pour le bonus.
Commit : "Ajout du logging pour inspecter le prompt augmenté"
~~~~

**Réponse de l’IA**

> **Pour le bonus**, regarde dans la console la section `Request` puis `messages`. Tu retrouveras le template suivant :
>
> {{userMessage}}
>
> Answer using the following information:
> {{contents}}

**Ce que j’ai appris**

Je retrouve ma question au début du message envoyé au modèle. La phrase en anglais me permet de repérer où commencent les passages ajoutés par LangChain4j. Je peux ainsi contrôler la recherche avant de juger la réponse.

## 03 — Reformuler une question de suivi

**Problème rencontré**

Dans la deuxième question, le pronom « il » ne précise pas le sujet à rechercher.

**Raison de l’utilisation de l’IA**

Intégrer le transformateur et vérifier le nom de la classe disponible dans le projet.

**Prompt utilisé**

~~~~text
Crée une nouvelle classe TestTransformationQuestion en copiant la structure de RagNaif.

Ajoute un CompressedQueryTransformer pour améliorer les questions de suivi.

Scénario de test (questions originales, pas celles de l’énoncé) :
Q1 : Qu’est-ce que le fine-tuning d’un modèle de langage ?
Q2 : Dans le support de cours, à quoi est-il comparé ?

Le code doit permettre de lancer une conversation interactive.

Ajoute des commentaires qui expliquent pourquoi on utilise CompressedQueryTransformer et ce qu’il change dans le prompt de recherche.

Commit : "Test 2 - CompressedQueryTransformer"
~~~~

**Réponse de l’IA**

> Transformation des questions de suivi avec `CompressingQueryTransformer`, nom officiel dans LangChain4j 1.24.0.

**Ce que j’ai appris**

Si je cherche uniquement « à quoi est-il comparé ? », il manque le mot « fine-tuning ». La reformulation utilise le premier échange pour remettre ce terme dans la requête de recherche. La question affichée à l’utilisateur reste la même.

## 04 — Choisir entre deux cours

**Problème rencontré**

Séparer les passages d’IA et de SQL et sélectionner la bonne source.

**Raison de l’utilisation de l’IA**

Créer deux index et observer la décision de routage dans les traces.

**Prompt utilisé**

~~~~text
Crée la classe TestRoutage.

Je veux utiliser 2 documents PDF différents (un sur l’IA / RAG, un sur un autre sujet que je choisis moi-même, par exemple un document technique ou un article).

- 2 EmbeddingStore distincts
- 2 ContentRetriever
- Un LanguageModelQueryRouter avec une Map<ContentRetriever, String> contenant des descriptions claires en français du contenu de chaque source
- Un DefaultRetrievalAugmentor qui utilise ce QueryRouter
- Assistant configuré avec retrievalAugmentor

Active le logging pour voir la décision de routage.

Ajoute un commentaire en haut de la classe :
// Cette partie (routage intelligent) a été assistée par IA (voir IA.md)

Commit : "Test 3 - Routage avec LanguageModelQueryRouter"
~~~~

**Réponse de l’IA**

> Compilation réussie. Les trois possibilités de routage ont été vérifiées avec Gemini simulé localement.

**Ce que j’ai appris**

Pour une question sur une jointure, le routeur peut choisir le cours de SQL avant de comparer les vecteurs. La description de la source guide ce choix. Les traces indiquent quel PDF a réellement été interrogé.

## 05 — Préciser le choix du deuxième PDF

**Problème rencontré**

Choisir un sujet suffisamment différent de l’IA.

**Raison de l’utilisation de l’IA**

Préciser le choix du support et son mode de chargement en réponse à la question de Codex.

**Prompt utilisé**

~~~~text
Voici des propositions concrètes et réalistes pour le **deuxième PDF** (différent du sujet IA/RAG) :

### Options recommandées

| PDF | Sujet | Pourquoi c’est bien | Facilité |
|-----|------|---------------------|----------|
| **java-collections.pdf** ou **spring-boot.pdf** | Programmation Java / Spring | Très crédible pour un étudiant EMSI | Facile à trouver |
| **sql-avance.pdf** ou **bases-de-donnees.pdf** | Bases de données | Clair et distinct de l’IA | Facile |
| **reseau-cisco.pdf** ou **ccna.pdf** | Réseaux | Completement différent | Moyen |
| **uml-modelisation.pdf** | UML / Conception | Technique mais pas IA | Facile |
| **histoire-informatique.pdf** | Histoire de l’informatique | Intéressant et original | Moyen |

### Ma recommandation

**Utilise un PDF sur les bases de données ou Java** (par exemple `sql.pdf` ou `java-oo.pdf`).

C’est :
- Facile à trouver
- Clairement différent du sujet RAG / IA
- Cohérent avec ton profil d’étudiant en informatique

---

### Comment l’intégrer dans le code

Tu peux faire les deux approches :

**Option 1 – Fixe (plus simple)**
```java
// Document 1 : IA / RAG
Document docIA = ClassPathDocumentLoader.loadDocument("ml.pdf", new ApacheTikaDocumentParser());

// Document 2 : autre sujet
Document docAutre = ClassPathDocumentLoader.loadDocument("sql.pdf", new ApacheTikaDocumentParser());
```

**Option 2 – Choix au lancement (plus flexible)**
```java
Scanner sc = new Scanner(System.in);
System.out.print("Chemin du 2ème PDF : ");
String chemin = sc.nextLine();
```
~~~~

**Réponse de l’IA**

> J’ai trouvé `SQL_3IIR_2024_2025.pdf` dans tes téléchargements.

**Ce que j’ai appris**

Le fichier porte le nom sql.pdf dans les ressources du projet. Je peux le charger par ce nom depuis le classpath sans dépendre du chemin de mon dossier Téléchargements.

## 06 — Éviter une recherche inutile

**Problème rencontré**

Répondre à une salutation sans ajouter de passages du cours.

**Raison de l’utilisation de l’IA**

Configurer une décision à trois valeurs et vérifier quand le moteur de recherche est appelé.

**Prompt utilisé**

~~~~text
Crée la classe TestPasDeRag.

Je veux un QueryRouter personnalisé (classe interne) qui décide si on doit utiliser le RAG ou non.

Le LM doit répondre uniquement par "oui", "non" ou "peut-être" à la question :
"Est-ce que la requête '{query}' porte sur l’IA ou le contenu du document fourni ?"

- Si "non" → retourner une liste vide de ContentRetriever
- Sinon → retourner le ContentRetriever du document

Utilise un PromptTemplate.

Configure un RetrievalAugmentor + Assistant.

Teste d’abord avec "Bonjour", puis avec une question liée au document.

Ajoute le commentaire :
// QueryRouter personnalisé "pas de RAG" assisté par IA (voir IA.md)

Commit : "Test 4 - QueryRouter personnalisé (pas de RAG)"
~~~~

**Réponse de l’IA**

> Le routeur est en place. Seul « non » renvoie une liste vide.

**Ce que j’ai appris**

Avec « Bonjour », une décision « non » évite de chercher dans le PDF. L’assistant peut quand même répondre. Si la réponse du routeur est « peut-être », le programme consulte le cours par précaution.

## 07 — Combiner le PDF et le Web

**Problème rencontré**

Éviter de joindre des passages du cours à une question qui concerne uniquement le Web.

**Raison de l’utilisation de l’IA**

Comparer les appels aux deux sources avant et après l’ajout du routage intelligent.

**Prompt utilisé**

~~~~text
Crée la classe TestAvecWeb.

- Reprends le RAG naïf
- Ajoute la dépendance langchain4j-web-search-engine-tavily
- Crée un TavilyWebSearchEngine (clé API à mettre en variable d’environnement ou constante)
- Crée un WebSearchContentRetriever
- Utilise un DefaultQueryRouter avec les 2 retrievers (PDF + Web)

Ensuite, pour le bonus, corrige le problème : quand la question n’a rien à voir avec le PDF, le PDF ne doit plus être utilisé.

Remplace le DefaultQueryRouter par un routage intelligent (similaire au Test 3 ou 4) qui décide si on utilise le PDF, le Web, ou les deux.

Active le logging.

Ajoute le commentaire IA.md.

Commit : "Test 5 - RAG + WebSearch + routage intelligent"
~~~~

**Réponse de l’IA**

> Pour la décision « Web seul », le compteur d’appels au PDF est resté inchangé et aucun extrait du tour précédent n’a été réinjecté.

**Ce que j’ai appris**

Le routeur par défaut interroge les deux sources à chaque tour. Pour éviter de retrouver le cours dans une réponse Web, je dois aussi tenir compte des extraits conservés en mémoire lors des tours précédents.

## 09 — Résumer le déroulement du TP

**Problème rencontré**

Présenter le travail dans l’ordre en huit lignes.

**Raison de l’utilisation de l’IA**

Synthétiser les étapes de la console à l’application Web.

**Prompt utilisé**

~~~~text
genere moi une pargraphe de 8 lignes qui explique le processus de cette conversation de a a z
~~~~

**Réponse de l’IA**

> J’ai ensuite mis en place un routage intelligent permettant de sélectionner le document pertinent entre deux supports portant sur l’IA et le SQL.

**Ce que j’ai appris**

Pour expliquer le TP, je peux suivre le trajet d’une question. Le programme la reformule si nécessaire, choisit où chercher, puis transmet les extraits retenus au modèle.

## 10 — Identifier les contributions de Codex

**Problème rencontré**

Comparer les mentions d’assistance avec le travail réalisé.

**Raison de l’utilisation de l’IA**

Vérifier les fichiers des deux projets et les messages de commit.

**Prompt utilisé**

~~~~text
est ce que les fichiers de ce tp ont un indice qui montre que codex a fiat tout le travail ?
~~~~

**Réponse de l’IA**

> la déclaration actuelle ne reflète pas entièrement l’étendue de l’assistance, puisque Codex a également participé aux tests 1 et 2 et à la création des projets.

**Ce que j’ai appris**

Le nom de l’auteur d’un commit ne dit pas comment le code a été produit. Pour décrire l’aide reçue, je dois revenir aux demandes et aux réponses, y compris pour les premières étapes.

## 11 — Contrôler les dépôts avant publication

**Problème rencontré**

Vérifier ce que GitHub recevrait et si les deux branches pouvaient être publiées.

**Raison de l’utilisation de l’IA**

Contrôler les fichiers suivis, les droits et le résultat d’un envoi simulé.

**Prompt utilisé**

~~~~text
le projet est pret pour le push dans github ? [https://github.com/ZED-abd/tp4-rag-tests](https://github.com/ZED-abd/tp4-rag-tests) [https://github.com/ZED-abd/tp4-rag-web](https://github.com/ZED-abd/tp4-rag-web)
~~~~

**Réponse de l’IA**

> Documenter les PDF nécessaires, puisqu’ils sont exclus de Git et indispensables à l’exécution.

**Ce que j’ai appris**

Le WAR peut contenir les deux PDF même si Git les ignore. Si je clone le dépôt sur un autre poste, il faut remettre les deux fichiers dans les ressources avant de compiler.

## 12 — Publier les commits existants

**Problème rencontré**

Publier les deux historiques sans modifier leur contenu.

**Raison de l’utilisation de l’IA**

Effectuer le push et comparer les identifiants des commits locaux et distants.

**Prompt utilisé**

~~~~text
fais le push sans faire ces corrections
~~~~

**Réponse de l’IA**

> Les deux branches `main` ont été vérifiées et correspondent exactement aux commits locaux.

**Ce que j’ai appris**

Une branche locale master peut alimenter la branche main sur GitHub. La comparaison des identifiants permet de vérifier quel commit a été publié à cet instant. Les modifications faites ensuite restent locales.

## 13 — Revenir à la structure du cours

**Problème rencontré**

Comparer la boucle console et la gestion de l’historique JSF avec les indications du TP 2.

**Raison de l’utilisation de l’IA**

Vérifier les types, la portée CDI et la transmission du premier échange à la deuxième question.

**Prompt utilisé**

~~~~text
[http://richard.grin.free.fr/emsi/rabat-ia/tp/tp4-rag/index.html](http://richard.grin.free.fr/emsi/rabat-ia/tp/tp4-rag/index.html)

1. **TP Tests :** si la réécriture du code de conversation n’est pas nécessaire, reprends celui de l’énoncé. Remplace les `var` signalés par des types explicites, puis relance les tests.
2. **TP Web :** vérifie où l’énoncé gère l’historique et pourquoi il utilise `@Dependent` pour `LlmClient`. Si tu n’as pas de raison claire de t’en écarter, reprends la structure du cours. Teste sur Payara avec une deuxième question qui dépend de la première.
~~~~

**Réponse de l’IA**

> Le test Payara a confirmé que « Et son seuil ? » recevait bien la première question sur le perceptron et sa réponse.

**Ce que j’ai appris**

Les cinq tests console peuvent appeler la même boucle avec des assistants différents. Dans la page Web, Bb conserve le texte affiché et ChatMemory garde le contexte. Avec @Dependent, le client suit la durée de vie du bean de vue. Une nouvelle conversation a donc sa propre mémoire.

## 14 — Vérifier les fiches d’assistance

**Problème rencontré**

Les deux fichiers ne retraçaient qu’une partie des demandes.

**Raison de l’utilisation de l’IA**

Comparer les fiches aux messages réels et aux cinq rubriques de la diapo 16.

**Prompt utilisé**

~~~~text
Avant le push, fais une dernière vérification : **une fiche par prompt réel**, avec les cinq rubriques et ce que tu as appris dans tes propres mots.
~~~~

**Réponse de l’IA**

> La diapo 16 de `ml.pdf` demande le texte de chaque question et un extrait réel de la réponse.

**Ce que j’ai appris**

Je dois pouvoir relier chaque fiche à un échange précis. Le résultat d’un essai local prouve que les étapes du programme s’enchaînent comme prévu. Il ne me renseigne pas sur la qualité des réponses de Gemini en ligne.
