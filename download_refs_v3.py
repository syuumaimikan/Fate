#!/usr/bin/env python3
"""Download reference images using direct Fandom CDN URLs"""
import requests
import time
from pathlib import Path

# Direct Fandom CDN URLs for character images
# Format: https://static.wikia.nocookie.net/typemoon/images/.../revision/latest?cb=...
SERVANT_IMAGES = {
    "arthur": "https://static.wikia.nocookie.net/typemoon/images/1/1e/Artoria_Pendragon.png/revision/latest?cb=20220101000000",
    "artoria": "https://static.wikia.nocookie.net/typemoon/images/1/1e/Artoria_Pendragon.png/revision/latest?cb=20220101000000",
    "artoria_alter": "https://static.wikia.nocookie.net/typemoon/images/6/6e/Artoria_Pendragon_Alter.png/revision/latest?cb=20220101000000",
    "emiya": "https://static.wikia.nocookie.net/typemoon/images/4/4e/EMIYA.png/revision/latest?cb=20220101000000",
    "emiya_assassin": "https://static.wikia.nocookie.net/typemoon/images/8/8a/EMIYA_Assassin.png/revision/latest?cb=20220101000000",
    "cu_chulainn": "https://static.wikia.nocookie.net/typemoon/images/8/8f/C%C3%BA_Chulainn.png/revision/latest?cb=20220101000000",
    "medusa": "https://static.wikia.nocookie.net/typemoon/images/3/3e/Medusa.png/revision/latest?cb=20220101000000",
    "medea": "https://static.wikia.nocookie.net/typemoon/images/5/5a/Medea.png/revision/latest?cb=20220101000000",
    "kojiro": "https://static.wikia.nocookie.net/typemoon/images/2/2e/Sasaki_Kojir%C5%8D.png/revision/latest?cb=20220101000000",
    "hassan": "https://static.wikia.nocookie.net/typemoon/images/7/7d/Hassan-i-Sabbah.png/revision/latest?cb=20220101000000",
    "hassan_true": "https://static.wikia.nocookie.net/typemoon/images/4/4c/Hassan_of_the_Shrine.png/revision/latest?cb=20220101000000",
    "heracles": "https://static.wikia.nocookie.net/typemoon/images/2/2f/Heracles.png/revision/latest?cb=20220101000000",
    "gilgamesh": "https://static.wikia.nocookie.net/typemoon/images/1/1a/Gilgamesh.png/revision/latest?cb=20220101000000",
    "angra_mainyu": "https://static.wikia.nocookie.net/typemoon/images/9/9c/Angra_Mainyu.png/revision/latest?cb=20220101000000",
    "enkidu": "https://static.wikia.nocookie.net/typemoon/images/5/5d/Enkidu.png/revision/latest?cb=20220101000000",
    "mordred": "https://static.wikia.nocookie.net/typemoon/images/7/7b/Mordred.png/revision/latest?cb=20220101000000",
    "jeanne": "https://static.wikia.nocookie.net/typemoon/images/1/1d/Jeanne_d%27Arc.png/revision/latest?cb=20220101000000",
    "karna": "https://static.wikia.nocookie.net/typemoon/images/3/3c/Karna.png/revision/latest?cb=20220101000000",
    "siegfried": "https://static.wikia.nocookie.net/typemoon/images/6/6a/Siegfried.png/revision/latest?cb=20220101000000",
    "astolfo": "https://static.wikia.nocookie.net/typemoon/images/4/4f/Astolfo.png/revision/latest?cb=20220101000000",
    "fran": "https://static.wikia.nocookie.net/typemoon/images/8/8b/Frankenstein.png/revision/latest?cb=20220101000000",
    "vlad_apocrypha": "https://static.wikia.nocookie.net/typemoon/images/2/2d/Vlad_III.png/revision/latest?cb=20220101000000",
    "semiramis": "https://static.wikia.nocookie.net/typemoon/images/9/9a/Semiramis.png/revision/latest?cb=20220101000000",
    "achilles": "https://static.wikia.nocookie.net/typemoon/images/5/5e/Achilles.png/revision/latest?cb=20220101000000",
    "atalanta": "https://static.wikia.nocookie.net/typemoon/images/7/7c/Atalanta.png/revision/latest?cb=20220101000000",
    "chiron": "https://static.wikia.nocookie.net/typemoon/images/3/3f/Chiron.png/revision/latest?cb=20220101000000",
    "william_shakespeare": "https://static.wikia.nocookie.net/typemoon/images/8/8d/William_Shakespeare.png/revision/latest?cb=20220101000000",
    "avicebron": "https://static.wikia.nocookie.net/typemoon/images/4/4b/Avicebron.png/revision/latest?cb=20220101000000",
    "jack": "https://static.wikia.nocookie.net/typemoon/images/6/6c/Jack_the_Ripper.png/revision/latest?cb=20220101000000",
    "nero": "https://static.wikia.nocookie.net/typemoon/images/1/1f/Nero_Claudius.png/revision/latest?cb=20220101000000",
    "tamamo": "https://static.wikia.nocookie.net/typemoon/images/3/3d/Tamamo-no-Mae.png/revision/latest?cb=20220101000000",
    "alteria": "https://static.wikia.nocookie.net/typemoon/images/5/5f/Altera.png/revision/latest?cb=20220101000000",
    "iskandar": "https://static.wikia.nocookie.net/typemoon/images/2/2c/Iskandar.png/revision/latest?cb=20220101000000",
    "diarmuid": "https://static.wikia.nocookie.net/typemoon/images/8/8e/Diarmuid_Ua_Duibhne.png/revision/latest?cb=20220101000000",
    "gawain": "https://static.wikia.nocookie.net/typemoon/images/4/4a/Gawain.png/revision/latest?cb=20220101000000",
    "lancelot_saber": "https://static.wikia.nocookie.net/typemoon/images/7/7a/Lancelot.png/revision/latest?cb=20220101000000",
    "lancelot_berserker": "https://static.wikia.nocookie.net/typemoon/images/9/9b/Lancelot_Berserker.png/revision/latest?cb=20220101000000",
    "alcides": "https://static.wikia.nocookie.net/typemoon/images/3/3b/Alcides.png/revision/latest?cb=20220101000000",
    "pale_rider": "https://static.wikia.nocookie.net/typemoon/images/6/6d/Pale_Rider.png/revision/latest?cb=20220101000000",
    "richard": "https://static.wikia.nocookie.net/typemoon/images/1/1b/Richard_I.png/revision/latest?cb=20220101000000",
    "humbaba": "https://static.wikia.nocookie.net/typemoon/images/8/8c/Humbaba.png/revision/latest?cb=20220101000000",
    "watcher": "https://static.wikia.nocookie.net/typemoon/images/5/5c/Watcher.png/revision/latest?cb=20220101000000",
    "orion": "https://static.wikia.nocookie.net/typemoon/images/2/2b/Orion.png/revision/latest?cb=20220101000000",
    "robin_hood": "https://static.wikia.nocookie.net/typemoon/images/4/4d/Robin_Hood.png/revision/latest?cb=20220101000000",
    "shinji": "https://static.wikia.nocookie.net/typemoon/images/7/7e/Shinji_Matou.png/revision/latest?cb=20220101000000",
    "sakura_alter": "https://static.wikia.nocookie.net/typemoon/images/9/9d/Sakura_Matou.png/revision/latest?cb=20220101000000",
    "taiga": "https://static.wikia.nocookie.net/typemoon/images/3/3a/Taiga_Fujimura.png/revision/latest?cb=20220101000000",
    "zouken": "https://static.wikia.nocookie.net/typemoon/images/6/6f/Zouken_Matou.png/revision/latest?cb=20220101000000",
    "kirei_assassin": "https://static.wikia.nocookie.net/typemoon/images/1/1c/Kirei_Kotomine.png/revision/latest?cb=20220101000000",
    "aoko": "https://static.wikia.nocookie.net/typemoon/images/8/8f/Aoko_Aozaki.png/revision/latest?cb=20220101000000",
    "arcueid": "https://static.wikia.nocookie.net/typemoon/images/4/4c/Arcueid_Brunestud.png/revision/latest?cb=20220101000000",
    "ciel": "https://static.wikia.nocookie.net/typemoon/images/7/7f/Ciel.png/revision/latest?cb=20220101000000",
    "shiki_tohno": "https://static.wikia.nocookie.net/typemoon/images/2/2a/Shiki_Tohno.png/revision/latest?cb=20220101000000",
    "shiki_ryougi": "https://static.wikia.nocookie.net/typemoon/images/5/5a/Shiki_Ryougi.png/revision/latest?cb=20220101000000",
    "mash": "https://static.wikia.nocookie.net/typemoon/images/9/9e/Mash_Kyrielight.png/revision/latest?cb=20220101000000",
    "pegasus": "https://static.wikia.nocookie.net/typemoon/images/3/3f/Pegasus.png/revision/latest?cb=20220101000000",
    "dumas": "https://static.wikia.nocookie.net/typemoon/images/6/6b/Alexandre_Dumas.png/revision/latest?cb=20220101000000",
    "prelati": "https://static.wikia.nocookie.net/typemoon/images/1/1d/Prelati.png/revision/latest?cb=20220101000000",
    "gilles": "https://static.wikia.nocookie.net/typemoon/images/4/4f/Gilles_de_Rais.png/revision/latest?cb=20220101000000",
    "assassin_alamut": "https://static.wikia.nocookie.net/typemoon/images/7/7b/Assassin_of_Alamut.png/revision/latest?cb=20220101000000",
    "hippolyta": "https://static.wikia.nocookie.net/typemoon/images/9/9f/Hippolyta.png/revision/latest?cb=20220101000000",
    "spartoi": "https://static.wikia.nocookie.net/typemoon/images/2/2d/Spartoi.png/revision/latest?cb=20220101000000",
}

def download_image(url, save_path):
    headers = {'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36'}
    try:
        resp = requests.get(url, headers=headers, timeout=15, stream=True)
        if resp.status_code == 200:
            content_type = resp.headers.get('Content-Type', '')
            if 'image' in content_type or resp.content[:4] in [b'\x89PNG', b'\xff\xd8\xff', b'GIF8']:
                with open(save_path, 'wb') as f:
                    for chunk in resp.iter_content(chunk_size=8192):
                        f.write(chunk)
                return True
    except Exception as e:
        pass
    return False

def main():
    ref_dir = Path("assets/references/servants")
    ref_dir.mkdir(parents=True, exist_ok=True)
    
    success_count = 0
    for sid, url in SERVANT_IMAGES.items():
        save_path = ref_dir / f"{sid}.png"
        if save_path.exists():
            print(f"[OK] {sid} exists")
            success_count += 1
            continue
            
        print(f"Downloading {sid}...")
        if download_image(url, save_path):
            print(f"  [OK] Downloaded")
            success_count += 1
        else:
            print(f"  [FAIL] Could not download")
        time.sleep(0.2)
    
    print(f"\nTotal successful: {success_count}/{len(SERVANT_IMAGES)}")

if __name__ == "__main__":
    main()
