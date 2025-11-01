from selenium import webdriver
from selenium.webdriver.chrome.service import Service
from selenium.webdriver.chrome.options import Options
from selenium.webdriver.common.by import By
from selenium.webdriver.support.ui import WebDriverWait
from selenium.webdriver.support import expected_conditions as EC
import mysql.connector
from datetime import datetime
import time

# ✅ Setup ChromeDriver (headless)
chrome_path = "C:/Users/Adarsh/Desktop/PROJECT/SCRAPING/SQL/drivers/chromedriver-win64/chromedriver.exe" # <-- CONFIRMED PATH
options = Options()
options.add_argument("--headless")
options.add_argument("--disable-gpu")
options.add_argument("--no-sandbox")
service = Service(chrome_path)
driver = webdriver.Chrome(service=service, options=options)

# ✅ Connect to MySQL
db = mysql.connector.connect(
    host="localhost",
    user="root",
    password="Adarsh@2003",  # <-- YOUR UPDATED PASSWORD
    database="stack_db"
)
cursor = db.cursor()

# ✅ Create table if not exists (already handled by schema creation, but harmless to keep)
cursor.execute("""
CREATE TABLE IF NOT EXISTS snapdeal_products (
    id INT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(255),
    price VARCHAR(50),
    link TEXT,
    description TEXT,
    scraped_at DATETIME
)
""")

# ✅ Load 1st page of search results
url = "https://www.snapdeal.com/search?keyword=bed"
driver.get(url)

# ✅ Wait until products load
WebDriverWait(driver, 10).until(
    EC.presence_of_all_elements_located((By.CLASS_NAME, "product-tuple-description"))
)
products = driver.find_elements(By.CLASS_NAME, "product-tuple-description")

# ✅ Loop through each product
for product in products:
    try:
        title = product.find_element(By.CLASS_NAME, "product-title").get_attribute("title")
        price = product.find_element(By.CLASS_NAME, "product-price").text
        link = product.find_element(By.TAG_NAME, "a").get_attribute("href")
        scraped_at = datetime.now().strftime('%Y-%m-%d %H:%M:%S')

        # Open product in new tab to get description
        driver.execute_script("window.open(arguments[0]);", link)
        driver.switch_to.window(driver.window_handles[1])

        description = "N/A"
        try:
            WebDriverWait(driver, 5).until(
                EC.presence_of_element_located((By.CLASS_NAME, "spec-section"))
            )
            description = driver.find_element(By.CLASS_NAME, "spec-section").text
        except:
            try:
                description = driver.find_element(By.CLASS_NAME, "product-desc").text
            except:
                try:
                    description = driver.find_element(By.CLASS_NAME, "details-section").text
                except:
                    pass

        driver.close()
        driver.switch_to.window(driver.window_handles[0])

        # ✅ Insert into MySQL
        cursor.execute("""
            INSERT INTO snapdeal_products (title, price, link, description, scraped_at)
            VALUES (%s, %s, %s, %s, %s)
        """, (title, price, link, description, scraped_at))

        print(f"✅ Inserted: {title}")
        time.sleep(1)  # polite delay

    except Exception as e:
        print("❌ Error:", e)

# ✅ Commit & Close
db.commit()
cursor.close()
db.close()
driver.quit()

print("\n🎉 Done! 1 page scraped and data saved to MySQL.")