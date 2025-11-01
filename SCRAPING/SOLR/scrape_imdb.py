import requests
import time

API_KEY = "4dc89c32"  # 🔁 Replace with your valid OMDb API key

def fetch_movie(title):
    url = f"http://www.omdbapi.com/?t={title}&apikey={API_KEY}"
    response = requests.get(url)
    if response.status_code == 200:
        data = response.json()
        if data["Response"] == "True":
            return {
                "id": f"movie_{data['imdbID']}",
                "title_txt": data["Title"],
                "year_i": int(data["Year"]) if data["Year"].isdigit() else None,
                "rating_f": float(data["imdbRating"]) if data["imdbRating"] != "N/A" else None,
                "genre_txt": data["Genre"],
                "plot_txt": data["Plot"],
                "actors_txt": data["Actors"],
                "url_s": f"https://www.imdb.com/title/{data['imdbID']}/"
            }
    return None

def upload_to_solr(docs, solr_url="http://localhost:8983/solr/movies/update?commit=true"):
    headers = {"Content-Type": "application/json"}
    response = requests.post(solr_url, json=docs, headers=headers)
    if response.status_code == 200:
        print("✅ Uploaded to Solr successfully.")
    else:
        print(f"❌ Solr upload failed: {response.status_code}")
        print(response.text)

if __name__ == "__main__":
    titles = [
            # Classics & Oscar Winners
    "Schindler's List", "Braveheart", "Good Will Hunting", "The Big Short", "The Social Network",
    "Catch Me If You Can", "The Revenant", "The Hateful Eight", "Once Upon a Time in Hollywood",
    "1917", "La La Land", "Mad Max: Fury Road", "Blade Runner", "Blade Runner 2049", "Arrival",
    "Prisoners", "Nightcrawler", "The Imitation Game", "A Separation", "Her", "Ex Machina",
    "The Grand Budapest Hotel", "Isle of Dogs", "Fantastic Mr. Fox", "The Shape of Water",
    "Spotlight", "Birdman", "Boyhood", "Room", "Manchester by the Sea", "The Florida Project",
    "Moonlight", "Cast Away", "The Terminal", "Warrior", "The Pursuit of Happyness", "Moneyball",
    "The Curious Case of Benjamin Button", "Hacksaw Ridge", "Bridge of Spies", "Sully",
    "The Theory of Everything", "The Man from Earth", "Green Book", "Hidden Figures", "Ford v Ferrari",
    "The Martian", "Edge of Tomorrow", "Oblivion", "Gravity", "Contact", "Minority Report", "Collateral",
    "Heat", "The Insider", "Insomnia", "Memento", "Following", "Requiem for a Dream", "Black Swan",
    "The Fountain", "No Country for Old Men", "American Beauty", "The King's Speech", "12 Years a Slave",
    "Hotel Rwanda", "Into the Wild", "127 Hours", "Everest", "Rescue Dawn", "Unbroken",

    # Sci-Fi & Action
    "Star Wars: A New Hope", "Star Wars: The Empire Strikes Back", "Star Wars: Return of the Jedi",
    "Rogue One: A Star Wars Story", "Solo: A Star Wars Story", "Guardians of the Galaxy", "Guardians of the Galaxy Vol. 2",
    "Captain Marvel", "Eternals", "Shang-Chi and the Legend of the Ten Rings", "Black Widow", "Doctor Strange",
    "Ant-Man", "Ant-Man and the Wasp", "The Incredible Hulk", "Thor", "Thor: The Dark World",
    "Captain America: The First Avenger", "Captain America: The Winter Soldier", "Avengers", "Avengers: Age of Ultron",
    "The Marvels", "Iron Man 2", "Iron Man 3", "The Matrix Reloaded", "The Matrix Revolutions",
    "The Hunger Games", "The Hunger Games: Catching Fire", "The Hunger Games: Mockingjay – Part 1",
    "The Hunger Games: Mockingjay – Part 2", "Pacific Rim", "Pacific Rim: Uprising", "In Time", "Looper", "Source Code",
    "Snowpiercer", "War of the Worlds", "I Am Legend", "World War Z", "The Day After Tomorrow", "Deep Impact",
    "Armageddon", "Interstellar 5555", "Elysium", "Chappie", "District 9", "The Fifth Element", "Total Recall",
    "Minority Report", "A.I. Artificial Intelligence", "Oblivion", "Edge of Tomorrow", "Ready Player One",

    # Comedy & Feel-Good
    "The Hangover", "The Hangover Part II", "The Hangover Part III", "Superbad", "21 Jump Street", "22 Jump Street",
    "Crazy, Stupid, Love", "The 40-Year-Old Virgin", "Knocked Up", "This Is 40", "Trainwreck", "Bridesmaids",
    "Pitch Perfect", "Pitch Perfect 2", "Pitch Perfect 3", "Mean Girls", "Legally Blonde", "Legally Blonde 2",
    "The Devil Wears Prada", "Miss Congeniality", "Miss Congeniality 2: Armed and Fabulous", "Notting Hill",
    "Love Actually", "Four Weddings and a Funeral", "The Holiday", "About Time", "500 Days of Summer",
    "The Intern", "Chef", "Julie & Julia", "The Bucket List", "We’re the Millers", "Horrible Bosses",
    "Horrible Bosses 2", "Game Night", "Date Night", "Crazy Rich Asians", "The Proposal", "While You Were Sleeping",

    # International Cinema
    "Amélie", "Cinema Paradiso", "Life Is Beautiful", "The Hunt", "Oldboy", "Memories of Murder",
    "The Wailing", "I Saw the Devil", "Train to Busan", "A Bittersweet Life", "Burning", "Shoplifters",
    "Drive My Car", "Rashomon", "Seven Samurai", "Yojimbo", "Throne of Blood", "Ran", "Ikiru",
    "Tokyo Story", "Harakiri", "Battle Royale", "Departures", "Nobody Knows", "Still Walking",
    "Capernaum", "Incendies", "The Secret in Their Eyes", "Wild Tales", "City of God", "Central Station",
    "The Motorcycle Diaries", "Pan's Labyrinth", "The Orphanage", "Roma", "The Lives of Others",

    # Animated
    "Toy Story", "Toy Story 2", "Toy Story 3", "Toy Story 4", "Finding Nemo", "Finding Dory", "Monsters, Inc.",
    "Monsters University", "Inside Out", "Soul", "Turning Red", "Luca", "Coco", "Ratatouille", "The Incredibles",
    "The Incredibles 2", "WALL·E", "Up", "Onward", "Brave", "Frozen", "Frozen II", "Tangled", "Moana", "Encanto",
    "Zootopia", "Big Hero 6", "Wreck-It Ralph", "Ralph Breaks the Internet", "Bolt", "Cars", "Cars 2", "Cars 3",
    "Lightyear", "A Bug's Life", "The Good Dinosaur", "Shrek", "Shrek 2", "Shrek the Third", "Shrek Forever After",
    "Puss in Boots", "Puss in Boots: The Last Wish", "Kung Fu Panda", "Kung Fu Panda 2", "Kung Fu Panda 3",
    "How to Train Your Dragon", "How to Train Your Dragon 2", "How to Train Your Dragon: The Hidden World",
    "The Croods", "The Croods: A New Age", "Megamind", "Despicable Me", "Despicable Me 2", "Despicable Me 3",
    "Minions", "Minions: The Rise of Gru", "Sing", "Sing 2", "The Secret Life of Pets", "The Secret Life of Pets 2",
    "Ice Age", "Ice Age: The Meltdown", "Ice Age: Dawn of the Dinosaurs", "Ice Age: Continental Drift",
    "Ice Age: Collision Course", "Rio", "Rio 2", "Epic", "Ferdinand"
    ]

    movies = []
    for title in titles:
        movie = fetch_movie(title)
        if movie:
            print(f"✅ Fetched: {movie['title_txt']}")
            movies.append(movie)
        else:
            print(f"❌ Failed to fetch: {title}")
        time.sleep(1)  # Pause to avoid API rate limit

    print(f"\n🎉 Total Movies Fetched: {len(movies)}")

    if movies:
        upload_to_solr(movies)
