import React, { useState } from "react";
import axios from "axios";

function App() {
  const [query, setQuery] = useState("");
  const [results, setResults] = useState([]);
  const [loading, setLoading] = useState(false);

  const handleSearch = async () => {
    if (!query.trim()) return;
    setLoading(true);

    try {const response = await axios.get(`http://localhost:8080/api/search?q=${encodeURIComponent(query)}`);

      setResults(response.data.results || []);
    } catch (error) {
      console.error("Search failed:", error);
    }

    setLoading(false);
  };

  return (
    <div className="min-h-screen bg-gray-100 px-6 py-10">
      <div className="max-w-3xl mx-auto">
        <h1 className="text-3xl font-bold text-center mb-6">🔍 Solr Multi-Core Search</h1>

        <div className="flex gap-4 mb-8">
          <input
            type="text"
            className="flex-1 p-3 rounded-lg border border-gray-300 shadow-sm"
            placeholder="Search keyword or sentence..."
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            onKeyDown={(e) => e.key === "Enter" && handleSearch()}
          />
          <button
            onClick={handleSearch}
            className="bg-blue-600 text-white px-6 py-3 rounded-lg hover:bg-blue-700"
          >
            Search
          </button>
        </div>

        {loading && <p className="text-center text-gray-500">Searching...</p>}

        {!loading && results.length > 0 && (
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-6">
            {results.map((item, index) => (
              <div key={index} className="bg-white p-4 rounded-xl shadow-md">
                {Object.entries(item).map(([key, value]) => (
                  <p key={key} className="text-sm">
                    <span className="font-semibold">{key}:</span>{" "}
                    {Array.isArray(value) ? value.join(", ") : String(value)}
                  </p>
                ))}
              </div>
            ))}
          </div>
        )}

        {!loading && results.length === 0 && query && (
          <p className="text-center text-gray-500">No results found.</p>
        )}
      </div>
    </div>
  );
}

export default App;
