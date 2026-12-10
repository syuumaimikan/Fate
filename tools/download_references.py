#!/usr/bin/env python3
"""
Download reference images for Fate servants from wikis
Images are saved to assets/references/ (gitignored)
"""
import os
import json
import requests
import time
from pathlib import Path
from urllib.parse import quote_plus

# Character list from the specs and existing models
SERVANTS = [
    {"id": "arthur", "name": "Artoria Pendragon", "search": "Artoria Pendragon Fate"},
    {"id": "artoria", "name": "Artoria Pendragon (Saber)", "search": "Artoria Pendragon Saber Fate stay night"},
    {"id": "artoria_alter", "name": "Artoria Pendragon Alter", "search": "Artoria Pendragon Alter Saber Alter Fate"},
    {"id": "emiya", "name": "EMIYA (Archer)", "search": "EMIYA Archer Fate stay night"},
    {"id": "emiya_assassin", "name": "EMIYA Assassin", "search": "EMIYA Assassin Fate"},
    {"id": "cu_chulainn", "name": "Cu Chulainn (Lancer)", "search": "Cu Chulainn Lancer Fate stay night"},
    {"id": "medusa", "name": "Medusa (Rider)", "search": "Medusa Rider Fate stay night"},
    {"id": "medea", "name": "Medea (Caster)", "search": "Medea Caster Fate stay night"},
    {"id": "kojiro", "name": "Sasaki Kojiro (Assassin)", "search": "Sasaki Kojiro Assassin Fate stay night"},
    {"id": "hassan", "name": "Hassan-i-Sabbah (Assassin)", "search": "Hassan i Sabbah Assassin Fate"},
    {"id": "hassan_true", "name": "Hassan True", "search": "Hassan True Assassin Fate"},
    {"id": "heracles", "name": "Heracles (Berserker)", "search": "Heracles Berserker Fate stay night"},
    {"id": "gilgamesh", "name": "Gilgamesh (Archer)", "search": "Gilgamesh Archer Fate stay night"},
    {"id": "angra_mainyu", "name": "Angra Mainyu", "search": "Angra Mainyu Fate"},
    {"id": "enkidu", "name": "Enkidu (Lancer)", "search": "Enkidu Lancer Fate Strange Fake"},
    {"id": "mordred", "name": "Mordred (Saber)", "search": "Mordred Saber Fate Apocrypha"},
    {"id": "jeanne", "name": "Jeanne d'Arc (Ruler)", "search": "Jeanne d'Arc Ruler Fate Apocrypha"},
    {"id": "karna", "name": "Karna (Lancer)", "search": "Karna Lancer Fate Apocrypha"},
    {"id": "siegfried", "name": "Siegfried (Saber)", "search": "Siegfried Saber Fate Apocrypha"},
    {"id": "astolfo", "name": "Astolfo (Rider)", "search": "Astolfo Rider Fate Apocrypha"},
    {"id": "fran", "name": "Frankenstein (Berserker)", "search": "Frankenstein Berserker Fate Apocrypha"},
    {"id": "vlad_apocrypha", "name": "Vlad III (Lancer)", "search": "Vlad III Lancer Fate Apocrypha"},
    {"id": "semiramis", "name": "Semiramis (Assassin)", "search": "Semiramis Assassin Fate Apocrypha"},
    {"id": "achilles", "name": "Achilles (Rider)", "search": "Achilles Rider Fate Apocrypha"},
    {"id": "atalanta", "name": "Atalanta (Archer)", "search": "Atalanta Archer Fate Apocrypha"},
    {"id": "chiron", "name": "Chiron (Archer)", "search": "Chiron Archer Fate Apocrypha"},
    {"id": "william_shakespeare", "name": "William Shakespeare (Caster)", "search": "William Shakespeare Caster Fate Apocrypha"},
    {"id": "avicebron", "name": "Avicebron (Caster)", "search": "Avicebron Caster Fate Apocrypha"},
    {"id": "jack", "name": "Jack the Ripper (Assassin)", "search": "Jack the Ripper Assassin Fate Apocrypha"},
    {"id": "mordred_lily", "name": "Mordred Lily (Saber)", "search": "Mordred Lily Saber Fate"},
    {"id": "nero", "name": "Nero Claudius (Saber)", "search": "Nero Claudius Saber Fate Extra"},
    {"id": "tamamo", "name": "Tamamo no Mae (Caster)", "search": "Tamamo no Mae Caster Fate Extra"},
    {"id": "iskandar", "name": "Iskandar (Rider)", "search": "Iskandar Rider Fate Zero"},
    {"id": "diarmuid", "name": "Diarmuid Ua Duibhne (Lancer)", "search": "Diarmuid Ua Duibhne Lancer Fate Zero"},
    {"id": "gawain", "name": "Gawain (Saber)", "search": "Gawain Saber Fate Extra"},
    {"id": "lancelot_saber", "name": "Lancelot (Saber)", "search": "Lancelot Saber Fate Zero"},
    {"id": "lancelot_berserker", "name": "Lancelot (Berserker)", "search": "Lancelot Berserker Fate Zero"},
    {"id": "alcides", "name": "Alcides (Archer)", "search": "Alcides Archer Fate Strange Fake"},
    {"id": "pale_rider", "name": "Pale Rider", "search": "Pale Rider Fate Strange Fake"},
    {"id": "richard", "name": "Richard I (Saber)", "search": "Richard I Saber Fate Strange Fake"},
    {"id": "humbaba", "name": "Humbaba", "search": "Humbaba Fate Strange Fake"},
    {"id": "watcher", "name": "Watcher", "search": "Watcher Fate Strange Fake"},
    {"id": "orion", "name": "Orion (Archer)", "search": "Orion Archer Fate Grand Order"},
    {"id": "robin_hood", "name": "Robin Hood (Archer)", "search": "Robin Hood Archer Fate Extra"},
    {"id": "shinji", "name": "Shinji Matou", "search": "Shinji Matou Fate stay night"},
    {"id": "sakura_alter", "name": "Sakura Matou Alter (Dark Sakura)", "search": "Sakura Matou Alter Dark Sakura Fate"},
    {"id": "taiga", "name": "Taiga Fujimura", "search": "Taiga Fujimura Fate stay night"},
    {"id": "zouken", "name": "Zouken Matou", "search": "Zouken Matou Fate stay night"},
    {"id": "kirei_assassin", "name": "Kirei Kotomine (Assassin)", "search": "Kirei Kotomine Assassin Fate"},
    {"id": "aoko", "name": "Aoko Aozaki", "search": "Aoko Aozaki Mahoutsukai no Yoru"},
    {"id": "arcueid", "name": "Arcueid Brunestud", "search": "Arcueid Brunestud Tsukihime"},
    {"id": "ciel", "name": "Ciel", "search": "Ciel Tsukihime"},
    {"id": "shiki_tohno", "name": "Shiki Tohno", "search": "Shiki Tohno Tsukihime"},
    {"id": "shiki_ryougi", "name": "Shiki Ryougi", "search": "Shiki Ryougi Kara no Kyoukai"},
    {"id": "mash", "name": "Mash Kyrielight", "search": "Mash Kyrielight Fate Grand Order"},
    {"id": "pegasus", "name": "Pegasus", "search": "Pegasus Fate"},
    {"id": "dumas", "name": "Alexandre Dumas", "search": "Alexandre Dumas Fate"},
    {"id": "prelati", "name": "Gilles de Rais (Prelati)", "search": "Gilles de Rais Prelati Fate"},
    {"id": "gilles", "name": "Gilles de Rais (Caster)", "search": "Gilles de Rais Caster Fate Zero"},
    {"id": "alteria", "name": "Alteria (Artoria)", "search": "Alteria Artoria Fate Extella"},
    {"id": "assassin_alamut", "name": "Hassan Alamut", "search": "Hassan Alamut Fate"},
    {"id": "hippolyta", "name": "Hippolyta", "search": "Hippolyta Fate"},
    {"id": "spartoi", "name": "Spartoi", "search": "Spartoi Fate"},
    {"id": "phantom_amazon", "name": "Phantom Amazon", "search": "Phantom Amazon Fate"},
    {"id": "phantom_knight", "name": "Phantom Knight", "search": "Phantom Knight Fate"},
    {"id": "phantom_lion", "name": "Phantom Lion", "search": "Phantom Lion Fate"},
    {"id": "phantom_swordsman", "name": "Phantom Swordsman", "search": "Phantom Swordsman Fate"},
    {"id": "phantom_wraith", "name": "Phantom Wraith", "search": "Phantom Wraith Fate"},
]

def download_image(url, save_path, max_retries=3):
    """Download an image from URL"""
    headers = {
        'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36'
    }
    for attempt in range(max_retries):
        try:
            resp = requests.get(url, headers=headers, timeout=15, stream=True)
            if resp.status_code == 200:
                content_type = resp.headers.get('Content-Type', '')
                if 'image' in content_type:
                    with open(save_path, 'wb') as f:
                        for chunk in resp.iter_content(chunk_size=8192):
                            f.write(chunk)
                    return True
        except Exception as e:
            print(f"  Attempt {attempt+1} failed: {e}")
            time.sleep(1)
    return False

def get_fandom_image_urls(character_name):
    """Get image URLs from Fate Fandom wiki"""
    safe_name = character_name.replace(' ', '_').replace('(', '').replace(')', '')
    urls = [
        f"https://static.wikia.nocookie.net/typemoon/images/thumb/{safe_name}.png/800px-{safe_name}.png",
        f"https://static.wikia.nocookie.net/typemoon/images/thumb/{safe_name}_Fate.png/800px-{safe_name}_Fate.png",
        f"https://vignette.wikia.nocookie.net/typemoon/images/thumb/{safe_name}.png/800px-{safe_name}.png",
    ]
    return urls

def main():
    ref_dir = Path("assets/references/servants")
    ref_dir.mkdir(parents=True, exist_ok=True)

    Path("assets/references/skills").mkdir(parents=True, exist_ok=True)
    Path("assets/references/noble_phantasms").mkdir(parents=True, exist_ok=True)
    Path("assets/references/ui").mkdir(parents=True, exist_ok=True)

    for servant in SERVANTS:
        sid = servant["id"]
        name = servant["name"]

        save_path = ref_dir / f"{sid}.reference.png"
        if save_path.exists():
            print(f"[OK] {sid} already exists")
            continue

        print(f"Downloading reference for {sid} ({name})...")

        urls = get_fandom_image_urls(name)
        success = False
        for url in urls:
            if download_image(url, save_path):
                print(f"  [OK] Downloaded from {url}")
                success = True
                break

        if not success:
            print(f"  [FAIL] Failed to download for {sid}")

        time.sleep(0.5)

    print("\nDone! Check assets/references/servants/")

if __name__ == "__main__":
    main()