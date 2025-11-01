import requests
import uuid
from datetime import datetime
import json

# Parameters
SUBREDDIT = "news"  # 👈 change to "technology", "movies", etc. if needed
POST_LIMIT = 50
SOLR_URL = "http://localhost:8983/solr/reddit/update?commit=true"

# Function to scrape
def scrape_reddit(subreddit, limit):
    headers = {"User-Agent": "Mozilla/5.0"}
    url = f"https://www.reddit.com/r/{subreddit}/hot.json?limit={limit}"
    resp = requests.get(url, headers=headers)

    if resp.status_code != 200:
        print(f"❌ Failed to fetch subreddit. Status: {resp.status_code}")
        return []

    data = resp.json()
    posts = data.get("data", {}).get("children", [])
    docs = []

    for post in posts:
        p = post["data"]
        doc = {
            "id": str(uuid.uuid4()),
            "title_txt": p.get("title", ""),
            "url_s": f"https://www.reddit.com{p.get('permalink', '')}",
            "author_s": p.get("author", ""),
            "score_i": p.get("score", 0),
            "timestamp_dt": datetime.utcfromtimestamp(p.get("created_utc")).isoformat() + "Z"
        }
        docs.append(doc)

    return docs

# Upload to Solr
def upload_to_solr(docs):
    if not docs:
        print("⚠️ No documents to upload.")
        return

    headers = {"Content-Type": "application/json"}
    resp = requests.post(SOLR_URL, data=json.dumps(docs), headers=headers)

    if resp.status_code == 200:
        print(f"✅ Uploaded {len(docs)} posts to Solr.")
    else:
        print(f"❌ Upload failed: {resp.status_code}")
        print(resp.text)

# Run
docs = scrape_reddit(SUBREDDIT, POST_LIMIT)
upload_to_solr(docs)
