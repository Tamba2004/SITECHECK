import base64
import json
from datetime import datetime
from pathlib import Path

from flask import Flask, abort, jsonify, render_template_string, request, send_from_directory

app = Flask(__name__)

DATA = Path(__file__).parent / "data"
DATA.mkdir(exist_ok=True)


def enregistrer_image(dossier: Path, nom: str, contenu_base64: str) -> str:
    # On garde uniquement le nom du fichier, jamais un chemin envoyé par le client
    nom_sur = Path(nom).name
    (dossier / nom_sur).write_bytes(base64.b64decode(contenu_base64))
    return nom_sur


@app.get("/api/ping")
def ping():
    return jsonify({"ok": True, "message": "Serveur SiteCheck actif"})


@app.post("/api/inspections")
def recevoir_inspection():
    donnees = request.get_json(silent=True)
    if not donnees or not donnees.get("uuid"):
        return jsonify({"ok": False, "erreur": "uuid manquant"}), 400

    uuid = Path(str(donnees["uuid"])).name
    dossier = DATA / uuid
    dossier.mkdir(exist_ok=True)

    # Photos : chaque photo arrive avec son nom et son contenu en base64
    noms_photos = []
    for photo in donnees.pop("photos", []):
        noms_photos.append(enregistrer_image(dossier, photo["nom"], photo["donnees"]))

    # Signature
    signature = donnees.pop("signature", None)
    nom_signature = None
    if signature:
        nom_signature = enregistrer_image(dossier, signature["nom"], signature["donnees"])

    donnees["photos"] = noms_photos
    donnees["signature"] = nom_signature

    # Renvoyer la même inspection remplace l'ancienne : pas de doublon
    (dossier / "inspection.json").write_text(
        json.dumps(donnees, ensure_ascii=False, indent=2), encoding="utf-8"
    )
    return jsonify({"ok": True, "uuid": uuid, "photos": len(noms_photos)})


@app.get("/api/inspections")
def lister_inspections():
    resultat = []
    for fichier in sorted(DATA.glob("*/inspection.json")):
        d = json.loads(fichier.read_text(encoding="utf-8"))
        resultat.append(
            {
                "uuid": d.get("uuid"),
                "templateId": d.get("templateId"),
                "siteId": d.get("siteId"),
                "anomalies": len(d.get("anomalies", [])),
                "photos": len(d.get("photos", [])),
            }
        )
    return jsonify(resultat)

PAGE = """
<!doctype html>
<html lang="fr">
<head>
<meta charset="utf-8">
<title>SiteCheck - Tableau de bord</title>
<style>
  body { font-family: Arial, sans-serif; margin: 24px; background: #f4f5f7; }
  h1, h2 { margin-bottom: 8px; }
  .cartes { display: flex; gap: 16px; flex-wrap: wrap; margin-bottom: 24px; }
  .carte { background: white; border-radius: 8px; padding: 16px 24px; min-width: 140px; }
  .carte b { font-size: 28px; display: block; }
  table { border-collapse: collapse; width: 100%; background: white; margin-bottom: 24px; }
  th, td { border: 1px solid #ddd; padding: 8px; text-align: left; vertical-align: top; }
  th { background: #eee; }
  .CRITIQUE { color: #b00020; font-weight: bold; }
  .MAJEURE { color: #d9730d; font-weight: bold; }
  .MINEURE { color: #666; }
  img { height: 90px; margin-right: 6px; border-radius: 4px; }
</style>
</head>
<body>
<h1>SiteCheck : tableau de bord</h1>

<div class="cartes">
  <div class="carte"><b>{{ inspections|length }}</b>Inspections reçues</div>
  <div class="carte"><b>{{ anomalies|length }}</b>Anomalies</div>
  <div class="carte"><b class="CRITIQUE">{{ graves["CRITIQUE"] }}</b>Critiques</div>
  <div class="carte"><b class="MAJEURE">{{ graves["MAJEURE"] }}</b>Majeures</div>
  <div class="carte"><b class="MINEURE">{{ graves["MINEURE"] }}</b>Mineures</div>
</div>

<h2>Anomalies signalées</h2>
<table>
  <tr><th>Gravité</th><th>Anomalie</th><th>Formulaire</th><th>Site</th><th>Date</th></tr>
  {% for i, a in anomalies %}
  <tr>
    <td class="{{ a.gravite }}">{{ a.gravite }}</td>
    <td>{{ a.description }}</td>
    <td>{{ i.templateId }}</td>
    <td>{{ i.siteId }}</td>
    <td>{{ i.date }}</td>
  </tr>
  {% else %}
  <tr><td colspan="5">Aucune anomalie</td></tr>
  {% endfor %}
</table>

<h2>Inspections reçues</h2>
<table>
  <tr><th>Date</th><th>Formulaire</th><th>Site</th><th>Anomalies</th><th>Photos</th><th>Signature</th></tr>
  {% for i in inspections %}
  <tr>
    <td>{{ i.date }}</td>
    <td>{{ i.templateId }}</td>
    <td>{{ i.siteId }}</td>
    <td>{{ i.anomalies|length }}</td>
    <td>
      {% for p in i.photos %}
        <a href="/fichiers/{{ i.uuid }}/{{ p }}"><img src="/fichiers/{{ i.uuid }}/{{ p }}"></a>
      {% endfor %}
    </td>
    <td>
      {% if i.signature %}<img src="/fichiers/{{ i.uuid }}/{{ i.signature }}">{% else %}Aucune{% endif %}
    </td>
  </tr>
  {% else %}
  <tr><td colspan="6">Aucune inspection reçue</td></tr>
  {% endfor %}
</table>
</body>
</html>
"""


def charger_toutes():
    liste = []
    for fichier in DATA.glob("*/inspection.json"):
        d = json.loads(fichier.read_text(encoding="utf-8"))
        d["date"] = datetime.fromtimestamp(d.get("creeLe", 0) / 1000).strftime("%Y-%m-%d %H:%M")
        liste.append(d)
    liste.sort(key=lambda d: d.get("creeLe", 0), reverse=True)
    return liste


@app.get("/")
def tableau_de_bord():
    inspections = charger_toutes()
    anomalies = [(i, a) for i in inspections for a in i.get("anomalies", [])]
    graves = {
        g: sum(1 for _, a in anomalies if a.get("gravite") == g)
        for g in ("CRITIQUE", "MAJEURE", "MINEURE")
    }
    return render_template_string(PAGE, inspections=inspections, anomalies=anomalies, graves=graves)


@app.get("/fichiers/<uuid>/<nom>")
def fichier(uuid, nom):
    if uuid in (".", ".."):
        abort(404)
    return send_from_directory(DATA / uuid, nom)
if __name__ == "__main__":
    # 0.0.0.0 : l'émulateur Android doit pouvoir joindre le serveur
    app.run(host="0.0.0.0", port=5000, debug=True)