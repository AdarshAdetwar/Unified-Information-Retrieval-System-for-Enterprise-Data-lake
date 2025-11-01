import requests
from telethon.sync import TelegramClient

api_id = 20142864
api_hash = 'c7e81381c731ddf3a16479bfafe363f2'
channel = 'techguide'  # Change this if needed
solr_url = 'http://localhost:8983/solr/telegram_core/update?commit=true'

with TelegramClient('telegram_scraper', api_id, api_hash) as client:
    solr_docs = []
    for message in client.iter_messages(channel, limit=70):
        if not message.text:
            continue

        doc = {
            "id": f"telegram_{message.id}",
            "text_txt": message.text,
            "date_dt": message.date.strftime("%Y-%m-%dT%H:%M:%SZ"),
            "sender_s": str(message.sender_id),
            "source_s": "telegram"
        }
        solr_docs.append(doc)

    # Upload to Solr
    response = requests.post(solr_url, json=solr_docs, headers={"Content-Type": "application/json"})
    if response.status_code == 200:
        print(f"✅ Uploaded {len(solr_docs)} messages to Solr.")
    else:
        print(f"❌ Solr upload failed: {response.status_code}")
        print(response.text)
