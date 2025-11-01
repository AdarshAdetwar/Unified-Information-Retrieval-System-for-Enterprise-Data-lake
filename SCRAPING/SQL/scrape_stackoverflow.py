import requests
from bs4 import BeautifulSoup
import mysql.connector
from datetime import datetime

# Step 1: Scrape data
url = "https://stackoverflow.com/questions?tab=newest&page=156369"
headers = {
    "User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64)"
}
response = requests.get(url, headers=headers)
soup = BeautifulSoup(response.text, "html.parser")
questions = soup.select(".s-post-summary")

# Step 2: Connect to MySQL
db = mysql.connector.connect(
    host="localhost",
    user="root",
    password="Adarsh@2003",  # <-- UPDATED PASSWORD
    database="stack_db"
)
cursor = db.cursor()

# Step 3: Insert data
for q in questions:
    try:
        title_tag = q.select_one("h3 a")
        title = title_tag.text.strip()
        link = "https://stackoverflow.com" + title_tag["href"]

        vote_tag = q.select_one(".s-post-summary--stats-item-number")
        votes = int(vote_tag.text.strip()) if vote_tag else 0

        tag_elements = q.select(".s-post-summary--meta .post-tag")
        tags = ", ".join([tag.text for tag in tag_elements]) if tag_elements else ""

        desc_tag = q.select_one(".s-post-summary--content-excerpt")
        description = desc_tag.text.strip() if desc_tag else ""

        sql = """
        INSERT INTO stack_overflow_questions (title, link, votes, tags, description)
        VALUES (%s, %s, %s, %s, %s)
        """
        values = (title, link, votes, tags, description)
        cursor.execute(sql, values)

        print(f"✅ Inserted: {title[:60]}...")

    except Exception as e:
        print("❌ Skipped due to error:", e)

# Step 4: Commit and close
db.commit()
cursor.close()
db.close()

print("\n🎉 Data with descriptions inserted successfully!")