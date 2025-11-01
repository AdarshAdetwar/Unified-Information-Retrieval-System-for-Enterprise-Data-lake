from selenium import webdriver
from selenium.webdriver.chrome.service import Service
from selenium.webdriver.chrome.options import Options
from selenium.webdriver.common.by import By
from selenium.webdriver.support.ui import WebDriverWait
from selenium.webdriver.support import expected_conditions as EC
import mysql.connector
from datetime import datetime
import time

# ✅ Setup ChromeDriver
chrome_path = "C:/Users/Adarsh/Desktop/PROJECT/SCRAPING/SQL/drivers/chromedriver-win64/chromedriver.exe"
options = Options()
options.add_argument("--headless=new")  # New headless mode (better rendering)
options.add_argument("--disable-gpu")
options.add_argument("--window-size=1920,1080")
options.add_argument("user-agent=Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/137.0.0.0 Safari/537.36")

service = Service(chrome_path)
driver = webdriver.Chrome(service=service, options=options)

# ✅ Open Myntra Men’s T-shirts listing
driver.get("https://www.myntra.com/men-tshirts")

WebDriverWait(driver, 10).until(
    EC.presence_of_all_elements_located((By.CLASS_NAME, "product-base"))
)
time.sleep(3)

# ✅ MySQL connection
db = mysql.connector.connect(
    host="localhost",
    user="root",
    password="Adarsh@2003",  # <-- YOUR UPDATED PASSWORD
    database="stack_db"
)
cursor = db.cursor()

# ✅ Ensure description column exists (already handled by schema creation, but harmless to keep)
cursor.execute("SHOW COLUMNS FROM myntra_products LIKE 'description'")
if not cursor.fetchone():
    cursor.execute("ALTER TABLE myntra_products ADD COLUMN description TEXT")
    db.commit()

products = driver.find_elements(By.CLASS_NAME, "product-base")

for product in products:
    try:
        title = product.find_element(By.CLASS_NAME, "product-product").text
        try:
            price = product.find_element(By.CLASS_NAME, "product-discountedPrice").text
        except:
            price = product.find_element(By.CLASS_NAME, "product-price").text

        link = product.find_element(By.TAG_NAME, "a").get_attribute("href")
        scraped_at = datetime.now().strftime('%Y-%m-%d %H:%M:%S')

        # ✅ Scrape description from product page
        description = "N/A"
        try:
            driver.execute_script("window.open(arguments[0], '_blank');", link)
            driver.switch_to.window(driver.window_handles[1])
            WebDriverWait(driver, 10).until(
                EC.presence_of_element_located((By.XPATH, "//h4[contains(text(),'Product Details')]/following-sibling::p"))
            )
            desc_element = driver.find_element(By.XPATH, "//h4[contains(text(),'Product Details')]/following-sibling::p")
            description = desc_element.text.strip()
        except Exception as e:
            print(f"⚠️ Description not found for: {title} — {e}")
        finally:
            driver.close()
            driver.switch_to.window(driver.window_handles[0])

        # ✅ Insert into DB
        sql = "INSERT INTO myntra_products (title, price, link, scraped_at, description) VALUES (%s, %s, %s, %s, %s)"
        cursor.execute(sql, (title, price, link, scraped_at, description))
        print(f"✅ Inserted: {title[:50]}...")

        time.sleep(1)

    except Exception as e:
        print("❌ Skipped due to:", e)

# ✅ Wrap up
db.commit()
cursor.close()
db.close()
driver.quit()

print("\n🎉 All Myntra products with descriptions inserted successfully!")