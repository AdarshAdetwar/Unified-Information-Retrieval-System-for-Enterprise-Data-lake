import requests
from bs4 import BeautifulSoup
import mysql.connector

# Step 1: Scrape W3Schools Tutorials
url = "https://www.w3schools.com/js/"
response = requests.get(url)

if response.status_code == 200:
    soup = BeautifulSoup(response.text, "html.parser")
    tutorial_links = soup.select("a.ws-btn")

    scraped_data = []
    for link in tutorial_links:
        title = link.get_text(strip=True)
        href = link.get("href")
        full_link = "https://www.w3schools.com" + href
        scraped_data.append((title, full_link))

    print(f"✅ Scraped {len(scraped_data)} tutorials.")
else:
    print(" Failed to fetch tutorials")
    exit()

# Step 2: Store in MySQL
try:
    db = mysql.connector.connect(
        host="localhost",
        user="root",
        password="Adarsh@2003",  # <-- UPDATED PASSWORD
        database="stack_db"
    )
    cursor = db.cursor()

    insert_query = "INSERT INTO w3schools_tutorials (title, link) VALUES (%s, %s)"

    cursor.executemany(insert_query, scraped_data)
    db.commit()

    print(f" Inserted {cursor.rowcount} rows into 'w3schools_tutorials'.")

except mysql.connector.Error as err:
    print(f" MySQL Error: {err}")
finally:
    if db.is_connected():
        cursor.close()
        db.close()
        