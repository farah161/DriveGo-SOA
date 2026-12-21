# Workflow Git

```bash
git init
git add .
git commit -m "chore: initialize DriveGo SOA project"
git branch -M main
# git remote add origin <URL du dépôt de votre groupe>
# git push -u origin main
```

Branches recommandées : `feature/lot1-platform`, `feature/lot2-reservation`, `feature/lot3-contracts-services`, `feature/frontend`. Lot 3 fusionne les contrats en premier. Tous partent de main, PR relues et CI réussie avant merge. Ne jamais committer `.env`, fichiers `target` ou données locales.

Commandes utiles : `git switch -c feature/lot2-reservation`, `git add reservation`, `git commit -m "feat: reservation orchestration"`, `git push -u origin feature/lot2-reservation`. Dans GitHub, onglet Actions : inspecter le workflow DriveGo CI. Aucun dépôt ni exécution CI distante n'a été créé par cette livraison.
