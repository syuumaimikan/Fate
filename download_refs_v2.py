#!/usr/bin/env python3
"""Download reference images from Fate Fandom wiki using their API"""
import requests
import json
import time
from pathlib import Path

# All 60+ servants with their wiki page names
SERVANTS = [
    {"id": "arthur", "wiki": "Artoria_Pendragon", "class": "Saber"},
    {"id": "artoria", "wiki": "Artoria_Pendragon", "class": "Saber"},
    {"id": "artoria_alter", "wiki": "Artoria_Pendragon_Alter", "class": "Saber"},
    {"id": "emiya", "wiki": "EMIYA", "class": "Archer"},
    {"id": "emiya_assassin", "wiki": "EMIYA_(Assassin)", "class": "Assassin"},
    {"id": "cu_chulainn", "wiki": "C%C3%BA_Chulainn", "class": "Lancer"},
    {"id": "medusa", "wiki": "Medusa", "class": "Rider"},
    {"id": "medea", "wiki": "Medea", "class": "Caster"},
    {"id": "kojiro", "wiki": "Sasaki_Kojir%C5%8D", "class": "Assassin"},
    {"id": "hassan", "wiki": "Hassan-i-Sabbah", "class": "Assassin"},
    {"id": "hassan_true", "wiki": "Hassan_of_the_Shrine", "class": "Assassin"},
    {"id": "heracles", "wiki": "Heracles", "class": "Berserker"},
    {"id": "gilgamesh", "wiki": "Gilgamesh", "class": "Archer"},
    {"id": "angra_mainyu", "wiki": "Angra_Mainyu", "class": "Avenger"},
    {"id": "enkidu", "wiki": "Enkidu", "class": "Lancer"},
    {"id": "mordred", "wiki": "Mordred", "class": "Saber"},
    {"id": "jeanne", "wiki": "Jeanne_d%27Arc", "class": "Ruler"},
    {"id": "karna", "wiki": "Karna", "class": "Lancer"},
    {"id": "siegfried", "wiki": "Siegfried", "class": "Saber"},
    {"id": "astolfo", "wiki": "Astolfo", "class": "Rider"},
    {"id": "fran", "wiki": "Frankenstein_(Fate)", "class": "Berserker"},
    {"id": "vlad_apocrypha", "wiki": "Vlad_III_(Fate)", "class": "Lancer"},
    {"id": "semiramis", "wiki": "Semiramis", "class": "Assassin"},
    {"id": "achilles", "wiki": "Achilles_(Fate)", "class": "Rider"},
    {"id": "atalanta", "wiki": "Atalanta", "class": "Archer"},
    {"id": "chiron", "wiki": "Chiron_(Fate)", "class": "Archer"},
    {"id": "william_shakespeare", "wiki": "William_Shakespeare_(Fate)", "class": "Caster"},
    {"id": "avicebron", "wiki": "Avicebron", "class": "Caster"},
    {"id": "jack", "wiki": "Jack_the_Ripper_(Fate)", "class": "Assassin"},
    {"id": "nero", "wiki": "Nero_Claudius", "class": "Saber"},
    {"id": "tamamo", "wiki": "Tamamo-no-Mae", "class": "Caster"},
    {"id": "alteria", "wiki": "Altera", "class": "Saber"},
    {"id": "iskandar", "wiki": "Iskandar", "class": "Rider"},
    {"id": "diarmuid", "wiki": "Diarmuid_Ua_Duibhne", "class": "Lancer"},
    {"id": "gawain", "wiki": "Gawain_(Fate)", "class": "Saber"},
    {"id": "lancelot_saber", "wiki": "Lancelot_(Fate)", "class": "Saber"},
    {"id": "lancelot_berserker", "wiki": "Lancelot_(Berserker)", "class": "Berserker"},
    {"id": "alcides", "wiki": "Alcides", "class": "Archer"},
    {"id": "pale_rider", "wiki": "Pale_Rider_(Fate)", "class": "Rider"},
    {"id": "richard", "wiki": "Richard_I_(Fate)", "class": "Saber"},
    {"id": "humbaba", "wiki": "Humbaba_(Fate)", "class": "Berserker"},
    {"id": "watcher", "wiki": "Watcher_(Fate)", "class": "Watcher"},
    {"id": "orion", "wiki": "Orion_(Fate)", "class": "Archer"},
    {"id": "robin_hood", "wiki": "Robin_Hood_(Fate)", "class": "Archer"},
    {"id": "shinji", "wiki": "Shinji_Matou", "class": "Master"},
    {"id": "sakura_alter", "wiki": "Sakura_Matou", "class": "Alter_Ego"},
    {"id": "taiga", "wiki": "Taiga_Fujimura", "class": "Master"},
    {"id": "zouken", "wiki": "Zouken_Matou", "class": "Master"},
    {"id": "kirei_assassin", "wiki": "Kirei_Kotomine", "class": "Assassin"},
    {"id": "aoko", "wiki": "Aoko_Aozaki", "class": "Caster"},
    {"id": "arcueid", "wiki": "Arcueid_Brunestud", "class": "Moon_Cancer"},
    {"id": "ciel", "wiki": "Ciel_(Tsukihime)", "class": "Caster"},
    {"id": "shiki_tohno", "wiki": "Shiki_Tohno", "class": "Assassin"},
    {"id": "shiki_ryougi", "wiki": "Shiki_Ryougi", "class": "Assassin"},
    {"id": "mash", "wiki": "Mash_Kyrielight", "class": "Shielder"},
    {"id": "pegasus", "wiki": "Pegasus_(Fate)", "class": "Phantasmal"},
    {"id": "dumas", "wiki": "Alexandre_Dumas_(Fate)", "class": "Caster"},
    {"id": "prelati", "wiki": "Prelati_(Fate)", "class": "Caster"},
    {"id": "gilles", "wiki": "Gilles_de_Rais_(Caster)", "class": "Caster"},
    {"id": "assassin_alamut", "wiki": "Assassin_of_Alamut", "class": "Assassin"},
    {"id": "hippolyta", "wiki": "Hippolyta_(Fate)", "class": "Rider"},
    {"id": "spartoi", "wiki": "Spartoi", "class": "Phantasmal"},
    {"id": "phantom_amazon", "wiki": "Phantom_Amazon", "class": "Phantasmal"},
    {"id": "phantom_knight", "wiki": "Phantom_Knight", "class": "Phantasmal"},
    {"id": "phantom_lion", "wiki": "Phantom_Lion", "class": "Phantasmal"},
    {"id": "phantom_swordsman", "wiki": "Phantom_Swordsman", "class": "Phantasmal"},
    {"id": "phantom_wraith", "wiki": "Phantom_Wraith", "class": "Phantasmal"},
]

def get_fandom_images(page_name, max_images=5):
    """Get image URLs from Fate Fandom wiki"""
    url = f"https://typemoon.fandom.com/api/v1/Articles/Details?titles={page_name}"
    headers = {'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36'}
    try:
        resp = requests.get(url, headers=headers, timeout=10)
        data = resp.json()
        pages = data.get('items', {})
        for page in pages.values():
            images = page.get('images', [])
            urls = []
            for img in images[:max_images]:
                src = img.get('src', '')
                if src and ('png' in src.lower() or 'jpg' in src.lower() or 'jpeg' in src.lower()):
                    urls.append(src)
            return urls
    except Exception as e:
        print(f"  Error fetching {page_name}: {e}")
    return []

def download_image(url, save_path):
    """Download an image"""
    headers = {'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36'}
    try:
        resp = requests.get(url, headers=headers, timeout=15, stream=True)
        if resp.status_code == 200:
            with open(save_path, 'wb') as f:
                for chunk in resp.iter_content(chunk_size=8192):
                    f.write(chunk)
            return True
    except Exception as e:
        print(f"  Download failed: {e}")
    return False

def main():
    ref_dir = Path("assets/references/servants")
    ref_dir.mkdir(parents=True, exist_ok=True)
    
    for s in SERVANTS:
        sid = s["id"]
        wiki = s["wiki"]
        save_path = ref_dir / f"{sid}.png"
        
        if save_path.exists():
            print(f"[OK] {sid} exists")
            continue
            
        print(f"Fetching {sid} ({wiki})...")
        urls = get_fandom_images(wiki, max_images=3)
        success = False
        for url in urls:
            if download_image(url, save_path):
                print(f"  [OK] Downloaded from {url}")
                success = True
                break
        
        if not success:
            print(f"  [FAIL] Could not download {sid}")
            
        time.sleep(0.3)

if __name__ == "__main__":
    main()
