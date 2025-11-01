import React from "react";
import { Search } from "lucide-react";
import ResultCard from "./ResultCard";

const ResultList = ({ results, isLoading }) => {
  if (isLoading) {
    return (
      <div className="flex flex-col items-center justify-center py-20">
        <div className="relative">
          <div className="w-16 h-16 border-4 border-purple-200 rounded-full animate-spin"></div>
          <div
            className="w-16 h-16 border-4 border-purple-600 rounded-full animate-spin absolute top-0 left-0"
            style={{
              borderRightColor: "transparent",
              animationDirection: "reverse",
              animationDuration: "0.8s",
            }}
          ></div>
        </div>
        <p className="mt-4 text-gray-600 font-medium">Searching across all data sources...</p>
      </div>
    );
  }

  if (!results || results.length === 0) {
    return (
      <div className="text-center py-20">
        <div className="w-24 h-24 mx-auto mb-6 bg-gradient-to-br from-gray-100 to-gray-200 rounded-full flex items-center justify-center">
          <Search className="w-12 h-12 text-gray-400" />
        </div>
        <h3 className="text-2xl font-bold text-gray-800 mb-2">No results found</h3>
        <p className="text-gray-500">Try adjusting your search terms or filters</p>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      {results.map((result, index) => (
        <ResultCard key={`${result.id || "res"}-${index}`} result={result} />
      ))}
    </div>
  );
};

export default ResultList;
