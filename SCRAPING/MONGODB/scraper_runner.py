import requests
from bs4 import BeautifulSoup
from pymongo import MongoClient
from datetime import datetime

# ----------------------------------
# MongoDB Setup
# ----------------------------------
client = MongoClient("mongodb://localhost:27017/")
db = client["scraper_db"]

# # Clear existing collections before inserting new data
# db.books.delete_many({})
# db.crypto.delete_many({})
# db.foodfacts.delete_many({})
# db.universities.delete_many({})
# db.quotes.delete_many({})

# ----------------------------------
# Books Scraper (OpenLibrary)
# ----------------------------------
def scrape_books():
    subjects = ["science_fiction", "history", "technology", "philosophy"]
    for subject in subjects:
        url = f"https://openlibrary.org/subjects/{subject}.json?limit=5"
        response = requests.get(url).json()

        books = []
        for work in response.get("works", []):
            year = work.get("first_publish_year")
            books.append({
                "title": work.get("title"),
                "authors": [a["name"] for a in work.get("authors", [])],
                "first_publish_year": year,
                "subjects": work.get("subject", []),
                "subject_key": subject,
                "timestamp": datetime.strptime(str(year), "%Y") if year else None  # ✅ Use publish year
            })

        if books:
            db.books.insert_many(books)
            print(f"✅ Inserted {len(books)} {subject} books")

# ----------------------------------
# Crypto Scraper (CoinGecko)
# ----------------------------------
def scrape_crypto():
    url = "https://api.coingecko.com/api/v3/coins/markets"
    params = {"vs_currency": "usd", "order": "market_cap_desc", "per_page": 10, "page": 1}
    response = requests.get(url, params=params).json()

    cryptos = []
    for coin in response:
        try:
            ts = datetime.fromisoformat(coin["last_updated"].replace("Z", "+00:00"))  # ✅ Use last_updated
        except Exception:
            ts = datetime.utcnow()

        cryptos.append({
            "name": coin["name"],
            "symbol": coin["symbol"],
            "price": coin["current_price"],
            "market_cap": coin["market_cap"],
            "volume": coin["total_volume"],
            "last_updated": coin["last_updated"],
            "timestamp": ts
        })

    if cryptos:
        db.crypto.insert_many(cryptos)
        print(f"✅ Inserted {len(cryptos)} crypto records")

# ----------------------------------
# FoodFacts Scraper (OpenFoodFacts)
# ----------------------------------
def scrape_foodfacts():
    url = "https://world.openfoodfacts.org/category/snacks.json"
    data = requests.get(url).json()

    products = []
    for product in data.get("products", [])[:10]:
        products.append({
            "name": product.get("product_name"),
            "brands": product.get("brands"),
            "categories": product.get("categories"),
            "ingredients": product.get("ingredients_text"),
            "nutriments": product.get("nutriments"),
            "timestamp": datetime.utcnow()  # No real date available
        })

    if products:
        db.foodfacts.insert_many(products)
        print(f"✅ Inserted {len(products)} food items")

# ----------------------------------
# Universities Scraper (Hipolabs)
# ----------------------------------
def scrape_universities():
    countries = ["India", "United States", "Canada", "United Kingdom"]

    for country in countries:
        url = f"http://universities.hipolabs.com/search?country={country}"
        response = requests.get(url).json()

        universities = []
        for uni in response:
            universities.append({
                "name": uni["name"],
                "country": uni["country"],
                "domains": uni["domains"],
                "web_pages": uni["web_pages"],
                "timestamp": datetime.utcnow()  # No publish date
            })

        if universities:
            db.universities.insert_many(universities)
            print(f"✅ Inserted {len(universities)} universities from {country}")

# ----------------------------------
# Quotes Scraper (QuotesToScrape)
# ----------------------------------
def scrape_quotes():
    url = "http://quotes.toscrape.com/"
    response = requests.get(url)
    soup = BeautifulSoup(response.text, "html.parser")

    quotes = []
    for quote in soup.select(".quote"):
        text = quote.find("span", class_="text").get_text()
        author = quote.find("small", class_="author").get_text()
        tags = [tag.get_text() for tag in quote.find_all("a", class_="tag")]

        quotes.append({
            "text": text,
            "author": author,
            "tags": tags,
            "timestamp": datetime.utcnow()  # No real-world timestamp
        })

    if quotes:
        db.quotes.insert_many(quotes)
        print(f"✅ Inserted {len(quotes)} quotes")

# ----------------------------------
# Main Runner
# ----------------------------------
if __name__ == "__main__":
    scrape_books()
    scrape_crypto()
    scrape_foodfacts()
    scrape_universities()
    scrape_quotes()

    print("🎉 All scrapers completed and data saved to MongoDB!")
