import requests
import hashlib
from datetime import datetime
import xml.etree.ElementTree as ET

SOLR_URL = "http://localhost:8983/solr/news/update?commit=true"

RSS_FEEDS = [
    # 🌍 NDTV
    "https://feeds.feedburner.com/ndtvnews-world-news",
    "https://feeds.feedburner.com/ndtvnews-india-news",
    "https://feeds.feedburner.com/ndtvprofit-latest",
    "https://feeds.feedburner.com/ndtvsports-latest",
    "https://feeds.feedburner.com/ndtvmovies-latest",
    "https://feeds.feedburner.com/gadgets360-latest",
    "https://feeds.feedburner.com/ndtvscience-latest",
    "https://feeds.feedburner.com/ndtvnews-latest",

    # 🌍 BBC
    "http://feeds.bbci.co.uk/news/world/rss.xml",
    "http://feeds.bbci.co.uk/news/business/rss.xml",
    "http://feeds.bbci.co.uk/news/technology/rss.xml",
    "http://feeds.bbci.co.uk/news/entertainment_and_arts/rss.xml",
    "http://feeds.bbci.co.uk/news/science_and_environment/rss.xml",
    "http://feeds.bbci.co.uk/news/health/rss.xml",

    # 🌍 CNN
    "http://rss.cnn.com/rss/edition_world.rss",
    "http://rss.cnn.com/rss/edition_business.rss",
    "http://rss.cnn.com/rss/edition_technology.rss",
    "http://rss.cnn.com/rss/edition_entertainment.rss",

    # 🌍 Reuters
    "http://feeds.reuters.com/reuters/worldNews",
    "http://feeds.reuters.com/reuters/businessNews",
    "http://feeds.reuters.com/reuters/technologyNews",
    "http://feeds.reuters.com/reuters/entertainment",

    # 🌍 The Guardian
    "https://www.theguardian.com/world/rss",
    "https://www.theguardian.com/uk/business/rss",
    "https://www.theguardian.com/uk/technology/rss",
    "https://www.theguardian.com/culture/rss",
    "https://www.theguardian.com/science/rss",

    # 🌍 Al Jazeera
    "https://www.aljazeera.com/xml/rss/all.xml",
    "https://www.aljazeera.com/xml/rss/world.xml",
    "https://www.aljazeera.com/xml/rss/business.xml",
    "https://www.aljazeera.com/xml/rss/sports.xml",
    "https://www.aljazeera.com/xml/rss/technology.xml"
]

HEADERS = {
    "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64)",
    "Accept": "application/xml"
}

# Medium backfill — 6 months
HISTORICAL_DATES = [
    "20240301", "20240401", "20240501",
    "20240601", "20240701", "20240801"
]

articles = []
unique_ids = set()

def process_feed(feed_url):
    try:
        response = requests.get(feed_url, headers=HEADERS, timeout=15)
        response.raise_for_status()
        root = ET.fromstring(response.content)
    except Exception as e:
        print(f"❌ Failed to fetch {feed_url}: {e}")
        return []

    parsed = []
    for item in root.findall(".//item"):
        title = item.findtext("title")
        link = item.findtext("link")
        summary = item.findtext("description")
        if title and link:
            unique_id = "news_" + hashlib.md5(link.strip().encode('utf-8')).hexdigest()
            if unique_id in unique_ids:
                continue
            unique_ids.add(unique_id)
            parsed.append({
                "id": unique_id,
                "title_txt": title.strip(),
                "url_s": link.strip(),
                "summary_txt": summary.strip() if summary else "",
                "timestamp_dt": datetime.utcnow().isoformat() + "Z"
            })
    return parsed

def get_archived_url(feed_url, date):
    api_url = f"http://archive.org/wayback/available?url={feed_url}&timestamp={date}"
    try:
        resp = requests.get(api_url, timeout=10).json()
        return resp.get("archived_snapshots", {}).get("closest", {}).get("url")
    except Exception as e:
        print(f"❌ Failed to get archive for {feed_url} at {date}: {e}")
        return None

# 1️⃣ Fetch latest
for feed in RSS_FEEDS:
    articles.extend(process_feed(feed))
    print(f"✅ Latest → {feed} → {len(articles)} collected so far")

# 2️⃣ Fetch archived (6 months)
for date in HISTORICAL_DATES:
    for feed in RSS_FEEDS:
        archived_url = get_archived_url(feed, date)
        if archived_url:
            articles.extend(process_feed(archived_url))
            print(f"📦 Archived {date} → {feed} → {len(articles)} collected so far")

print(f"\n🎉 Total unique articles collected: {len(articles)}")

if articles:
    try:
        solr_response = requests.post(SOLR_URL, json=articles, headers={"Content-Type": "application/json"})
        solr_response.raise_for_status()
        print("✅ All data uploaded to Solr successfully.")
    except requests.RequestException as e:
        print("❌ Failed to upload to Solr:", e)
else:
    print("⚠️ No articles to upload.")
