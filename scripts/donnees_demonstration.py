"""
Jeu de données de démonstration pour LeatherFactory ERP.

Tout passe par l'API, jamais par SQL : chaque règle métier est donc réellement
validée — achats multi-qualités, mise en lots partielle, fiches de production en
deux temps, finitions répétées à l'outil, ventes, charges.

Les surfaces restent réalistes (~17 pi² par peau bovine, ~6,5 ovine, ~5,4 caprine)
et ne valent jamais 1 pi² par peau.

Usage — l'API doit tourner sur le port 8080 :

    python scripts/donnees_demonstration.py

Le script ajoute des données, il n'en supprime aucune. Pour repartir d'une base
vierge, videz d'abord les tables d'exploitation :

    TRUNCATE TABLE sales, lot_allocations, lot_quality_balances,
        treatment_chemical_usages, treatment_records, lot_events, lots,
        purchase_lines, purchases, expenses, chemical_stock_movements
        RESTART IDENTITY CASCADE;
    UPDATE chemical_products SET stock = 150, min_stock = 20;

Comptes, rôles, catalogue chimique, fournisseurs et clients sont conservés.
"""
import json
import urllib.request
import http.cookiejar
from datetime import date, datetime, timedelta

API = "http://localhost:8080/api"
jar = http.cookiejar.CookieJar()
opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(jar))


def call(method, path, body=None):
    data = json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(API + path, data=data, method=method,
                                 headers={"Content-Type": "application/json"})
    try:
        with opener.open(req) as response:
            raw = response.read().decode()
            return json.loads(raw) if raw else None
    except urllib.error.HTTPError as error:
        detail = error.read().decode()
        raise SystemExit(f"{method} {path} -> {error.code} {detail}")


def moment(days_ago, hour):
    return (datetime.now() - timedelta(days=days_ago)).replace(
        hour=hour, minute=0, second=0, microsecond=0).strftime("%Y-%m-%dT%H:%M:%S")


call("POST", "/login", {"username": "admin", "password": "rafik"})
print("connecte")

# ---------------------------------------------------------------- receptions
achats = [
    ("Abattoir Centre", "BOVIN", [
        ("PREMIER", 40, 410.0, 4.500),
        ("DEUXIEME", 8, 78.5, 3.800),
        ("ECART", 4, 36.2, 2.200)]),
    ("Collecte Nord", "BOVIN", [
        ("PREMIER", 25, 262.4, 4.600)]),
    ("Depot Sud", "OVIN", [
        ("PREMIER", 120, 96.5, 6.000),
        ("ECART", 15, 11.2, 3.200)]),
    ("Abattoir Centre", "CAPRIN", [
        ("DEUXIEME", 60, 42.8, 4.900)]),
]
recus = []
for fournisseur, espece, lignes in achats:
    recus.append(call("POST", "/purchases", {
        "supplier": fournisseur, "kind": espece,
        "lines": [{"quality": q, "pieces": p, "kilograms": k, "unitPrice": pu}
                  for q, p, k, pu in lignes]}))
    print(f"  {recus[-1]['id']:14} {fournisseur:16} {espece:7} "
          f"{recus[-1]['totalPieces']:3} peaux  {recus[-1]['totalAmount']:>9} DT")

ligne = {}
for achat in recus:
    for l in achat["lines"]:
        ligne[(achat["id"], l["quality"])] = l["id"]

# ------------------------------------------------------------- mise en lots
# Une ligne d'achat peut alimenter plusieurs lots : les 120 peaux ovines
# premieres sont servies a 100, laissant 20 en attente.
lots = {}
compositions = [
    ("bovin 1ere", [(ligne[(recus[0]["id"], "PREMIER")], 40),
                    (ligne[(recus[1]["id"], "PREMIER")], 25)], "Lot bovin premier choix"),
    ("ovin 1ere", [(ligne[(recus[2]["id"], "PREMIER")], 100)], "Lot ovin premier choix"),
    ("caprin 2eme", [(ligne[(recus[3]["id"], "DEUXIEME")], 60)], "Lot caprin deuxieme choix"),
]
for nom, parts, notes in compositions:
    lot = call("POST", "/lots", {
        "allocations": [{"lineId": lid, "pieces": n, "kilograms": 0} for lid, n in parts],
        "notes": notes})
    lots[nom] = lot
    print(f"  {lot['id']:14} {nom:12} {lot['receivedPieces']:3} peaux  {lot['receivedWeightKg']:>8} kg")

# ------------------------------------------------------------- production
def lancer(lot_id, stage, jours, heure, duree, operateur, foulon=None, outil=None,
           kg=0.0, peaux=0, eau=0.0, t0=None, ph0=None, chimie=(), notes=""):
    return call("POST", f"/lots/{lot_id}/treatments", {
        "stage": stage, "startedAt": moment(jours, heure), "durationMinutes": duree,
        "operatorName": operateur, "drumNumber": foulon, "toolName": outil,
        "inputKilograms": kg, "inputPieces": peaux, "waterVolumeLitres": eau,
        "temperatureStartC": t0, "phStart": ph0, "notes": notes,
        "chemicalUsages": [{"chemicalId": c, "quantity": q} for c, q in chimie]})


def cloturer(sheet_id, sortie, pertes, qualites, jours=None, heure=None, t1=None, ph1=None, notes=""):
    body = {"outputPieces": sortie, "wastePieces": pertes,
            "temperatureEndC": t1, "phEnd": ph1, "notes": notes,
            "qualityOutputs": [{"quality": q, "pieces": p, "kilograms": 0, "squareFeet": s}
                               for q, p, s in qualites]}
    if jours is not None:
        body["completedAt"] = moment(jours, heure)
    return call("PUT", f"/treatments/{sheet_id}/results", body)


chaux = "CH-LIME-CALCIUM-HYDROXIDE"
chrome = "CH-TAN-CHROMOSAL-B"
mimosa = "CH-TAN-MIMOSA"

A, B, C = lots["bovin 1ere"], lots["ovin 1ere"], lots["caprin 2eme"]

# --- lot bovin : chaine complete, deux finitions a l'outil
s = lancer(A["id"], "RIVIERE", 12, 7, 18 * 60, "Equipe Riviere", foulon="3",
           kg=672.4, peaux=65, eau=2400, t0=22, ph0=9.5,
           chimie=[(chaux, 32.5), (chrome, 18.0)], notes="Trempage long")
cloturer(s["id"], 62, 3, [("ABC", 50, 875.5), ("D", 9, 152.0), ("E", 3, 47.5)],
         jours=11, heure=6, t1=28, ph1=3.6)
s = lancer(A["id"], "ROUTANAGE", 9, 8, 6 * 60, "Equipe Routanage", foulon="5",
           kg=610.0, peaux=62, eau=900, t0=35, ph0=5.0,
           chimie=[(mimosa, 24.0)], notes="")
cloturer(s["id"], 62, 0, [("ABC", 50, 905.0), ("D", 9, 157.5), ("E", 3, 49.0)],
         jours=9, heure=14, t1=42, ph1=4.8)
s = lancer(A["id"], "FINITION", 6, 9, 3 * 60, "Sonia Ben Amor", outil="Ponceuse",
           kg=598.0, peaux=62, eau=0, notes="Poncage leger")
cloturer(s["id"], 62, 0, [("ABC", 50, 898.0), ("D", 9, 156.0), ("E", 3, 48.5)], jours=6, heure=12)
s = lancer(A["id"], "FINITION", 4, 8, 90, "Karim Trabelsi", outil="Presse a chaud",
           kg=596.0, peaux=62, eau=0, notes="Grainage")
cloturer(s["id"], 62, 0, [("ABC", 50, 894.5), ("D", 9, 155.0), ("E", 3, 48.0)], jours=4, heure=10)
print(f"  {A['id']} : Riviere, Routanage, 2 finitions")

# --- lot ovin : Riviere close, Routanage encore en cours
s = lancer(B["id"], "RIVIERE", 8, 6, 16 * 60, "Equipe Riviere", foulon="2",
           kg=80.4, peaux=100, eau=1800, t0=21, ph0=9.2,
           chimie=[(chaux, 18.0)], notes="")
cloturer(s["id"], 96, 4, [("ABC", 78, 511.0), ("D", 14, 88.5), ("E", 4, 24.0)],
         jours=7, heure=10, t1=27, ph1=3.5)
en_cours = lancer(B["id"], "ROUTANAGE", 1, 7, 8 * 60, "Equipe Routanage", foulon="5",
                  kg=74.0, peaux=96, eau=650, t0=34, ph0=5.1,
                  chimie=[(mimosa, 9.5)], notes="Foulon en cours")
print(f"  {B['id']} : Riviere close, Routanage EN COURS ({en_cours['id'][:8]})")

# --- lot caprin : Riviere close, pret a vendre en Wet Blue
s = lancer(C["id"], "RIVIERE", 5, 7, 14 * 60, "Equipe Riviere", foulon="4",
           kg=42.8, peaux=60, eau=1100, t0=22, ph0=9.4,
           chimie=[(chaux, 11.0)], notes="")
cloturer(s["id"], 57, 3, [("ABC", 45, 243.0), ("D", 9, 47.5), ("E", 3, 15.0)],
         jours=4, heure=9, t1=29, ph1=3.7)
print(f"  {C['id']} : Riviere close")

# ------------------------------------------------------------------ ventes
ventes = [
    (A["id"], "FINITION", "ABC", 320.0, 12.500, "Client export"),
    (A["id"], "FINITION", "D", 80.0, 8.400, "Tannerie locale"),
    (C["id"], "RIVIERE", "ABC", 20, 22.000, "Tannerie locale"),
]
for lot_id, etape, qualite, quantite, prix, client in ventes:
    v = call("POST", "/sales", {"lotId": lot_id, "client": client, "stage": etape,
                                "quality": qualite, "quantity": quantite, "unitPrice": prix})
    print(f"  {v['id']:14} {lot_id} {etape:9} {qualite:4} {v['quantity']:>7} {v['unit']:10} {v['totalAmount']:>9} DT")

# ----------------------------------------------------------------- charges
charges = [
    ("Produits chimiques - reappro", "PRODUITS_CHIMIQUES", 1240.0, 1),
    ("Electricite et eau", "ENERGIE", 295.5, 0),
    ("Salaires atelier", "SALAIRES", 4200.0, 35),
    ("Electricite et eau", "ENERGIE", 860.5, 32),
    ("Salaires atelier", "SALAIRES", 4200.0, 5),
    ("Electricite et eau", "ENERGIE", 910.0, 3),
    ("Entretien foulons", "MAINTENANCE", 340.0, 12),
    ("Transport livraison export", "TRANSPORT", 275.0, 6),
]
for libelle, categorie, montant, jours in charges:
    call("POST", "/accounting/expenses", {
        "label": libelle, "category": categorie, "amount": montant,
        "expenseDate": (date.today() - timedelta(days=jours)).isoformat(), "notes": ""})
print(f"  {len(charges)} charges enregistrees")

print("\njeu de donnees pret")
