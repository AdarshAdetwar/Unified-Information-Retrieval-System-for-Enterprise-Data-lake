import React from "react";
import { Search, Clock, TrendingUp } from "lucide-react";

const SearchBar = ({ searchQuery, setSearchQuery, performSearch, handleKeyPress, currentSort, setCurrentSort }) => {
  return (
    <div className="space-y-6">
      <div className="relative group">
        <div className="absolute -inset-1 bg-gradient-to-r from-purple-600 to-pink-600 rounded-2xl blur opacity-30 group-hover:opacity-50 transition duration-300"></div>
        <div className="relative flex items-center bg-white/90 backdrop-blur-xl rounded-2xl shadow-2xl border border-white/20">
          <div className="flex-1 flex items-center px-6 py-4">
            <Search className="w-6 h-6 text-gray-400 mr-3" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              onKeyPress={handleKeyPress}
              className="flex-1 bg-transparent text-lg placeholder-gray-400 border-none outline-none"
              placeholder="Search across all data sources..."
            />
          </div>
          <button
            onClick={performSearch}
            className="m-2 px-8 py-3 bg-gradient-to-r from-purple-600 to-pink-600 text-white rounded-xl font-medium hover:from-purple-700 hover:to-pink-700 transition-all duration-300 shadow-lg hover:shadow-xl transform hover:scale-105"
          >
            Search
          </button>
        </div>
      </div>

      <div className="flex gap-3 justify-center">
        <button
          onClick={() => {
            const newSort = currentSort === 'date-desc' ? 'date-asc' : 'date-desc';
            setCurrentSort(newSort);
            performSearch();
          }}
          className={`px-6 py-3 rounded-xl font-medium transition-all duration-300 flex items-center gap-2 ${
            currentSort.startsWith('date')
              ? 'bg-gradient-to-r from-blue-500 to-cyan-500 text-white shadow-lg'
              : 'bg-white/80 text-gray-600 hover:bg-white/90 shadow-md'
          }`}
        >
          <Clock className="w-4 h-4" />
          {currentSort === 'date-asc' ? 'Date ↑' : 'Date ↓'}
        </button>

        <button
          onClick={() => {
            setCurrentSort('popularity');
            performSearch();
          }}
          className={`px-6 py-3 rounded-xl font-medium transition-all duration-300 flex items-center gap-2 ${
            currentSort === 'popularity'
              ? 'bg-gradient-to-r from-orange-500 to-red-500 text-white shadow-lg'
              : 'bg-white/80 text-gray-600 hover:bg-white/90 shadow-md'
          }`}
        >
          <TrendingUp className="w-4 h-4" />
          Popularity
        </button>
      </div>
    </div>
  );
};

export default SearchBar;
