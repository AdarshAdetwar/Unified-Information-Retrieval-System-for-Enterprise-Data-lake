import React from "react";
import { Filter, Search, Database, FileText } from "lucide-react";

const SourceSidebar = ({ currentSource, setCurrentSource, sourceCounts, totalResults }) => {
  const sources = [
    { key: "all", name: "All Sources", icon: Database, count: totalResults },
    { key: "solr", name: "Solr", icon: Search, count: sourceCounts.solr || 0 },
    { key: "mysql", name: "MySQL", icon: Database, count: sourceCounts.mysql || 0 },
    { key: "mongo", name: "MongoDB", icon: FileText, count: sourceCounts.mongo || 0 },
  ];

  return (
    <div className="bg-white/80 backdrop-blur-xl rounded-2xl shadow-xl border border-white/20 p-6 sticky top-6">
      <h3 className="text-lg font-semibold text-gray-800 mb-6 flex items-center gap-2">
        <Filter className="w-5 h-5" />
        Data Sources
      </h3>

      <div className="space-y-2">
        {sources.map((source) => {
          const IconComponent = source.icon;
          return (
            <div
              key={source.key}
              onClick={() => setCurrentSource(source.key)}
              className={`flex items-center justify-between p-4 rounded-xl cursor-pointer transition-all duration-300 group ${
                currentSource === source.key
                  ? "bg-gradient-to-r from-purple-500 to-pink-500 text-white shadow-lg transform scale-105"
                  : "hover:bg-gray-50 hover:shadow-md"
              }`}
            >
              <div className="flex items-center gap-3">
                <IconComponent className={`w-5 h-5 ${currentSource === source.key ? "text-white" : "text-gray-500"}`} />
                <span className="font-medium">{source.name}</span>
              </div>
              <span
                className={`px-3 py-1 rounded-full text-sm font-bold ${
                  currentSource === source.key ? "bg-white/20 text-white" : "bg-gray-100 text-gray-600"
                }`}
              >
                {source.count}
              </span>
            </div>
          );
        })}
      </div>
    </div>
  );
};

export default SourceSidebar;
