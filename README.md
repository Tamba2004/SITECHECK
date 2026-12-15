# SITECHECK


Application Android d'inspections de sécurité qui fonctionne sans connexion, avec un serveur Flask qui reçoit les inspections. Projet final du cours de développement mobile (420-DA4-AS), Collège LaSalle.

## Fonctionnalités

- Connexion de l'inspecteur.
- Formulaires d'inspection, avec photos, anomalies et signature.
- Validation de l'inspection, historique et reprise d'un brouillon.
- Fonctionne hors ligne : les inspections sont enregistrées sur le téléphone, puis envoyées automatiquement au serveur.
- Tableau de bord web des anomalies, affiché par le serveur.

## Technologies

- Application Android : Kotlin, Jetpack Compose, Room, Retrofit, WorkManager, CameraX
- Serveur : Python, Flask

## Structure du dépôt

- android : application Android (package com.sitecheck)
- server : serveur Flask (app.py)
- docs : cahier des charges du projet

## Lancer le projet

1. Serveur : dans le dossier server, installer Flask (pip install flask), puis lancer python app.py. Le serveur écoute sur le port 5000, et la page d'accueil affiche le tableau de bord.
2. Application : ouvrir le dossier android dans Android Studio ou IntelliJ, créer un émulateur (API 34) et lancer l'application. L'émulateur joint le serveur à l'adresse 10.0.2.2:5000.

## Auteur

Wilfried Tamba Soh, étudiant en développement web au Collège LaSalle.
