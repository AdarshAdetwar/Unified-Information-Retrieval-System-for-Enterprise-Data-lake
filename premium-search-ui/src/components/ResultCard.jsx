import React from "react";
import { Clock, ExternalLink } from "lucide-react";

const ResultCard = ({ result }) => {
  const { title, description, url, source, subsource, tags, timestamp } = result;

  const renderContent = () => {
    if (source === "mongo") {
      try {
        const parsed = JSON.parse(description || "{}");
        switch (subsource) {
          case "books":
            return (
              <div className="space-y-3 text-sm">
                <div className="grid grid-cols-2 gap-4">
                  <div>
                    <span className="font-semibold text-gray-600">Author:</span>
                    <p>{parsed.author || "Unknown"}</p>
                  </div>
                  <div>
                    <span className="font-semibold text-gray-600">Category:</span>
                    <p>{parsed.subject_key || "N/A"}</p>
                  </div>
                </div>
                <div>
                  <span className="font-semibold text-gray-600">Subjects:</span>
                  <p>{(parsed.subjects || []).slice(0, 3).join(", ")}...</p>
                </div>
              </div>
            );
          case "crypto":
            return (
              <div className="grid grid-cols-2 gap-4 text-sm">
                <div>
                  <span className="font-semibold text-gray-600">Symbol:</span>
                  <p>{parsed.symbol}</p>
                  <span className="font-semibold text-gray-600">Price:</span>
                  <p className="text-green-600 font-bold">₹{parsed.price}</p>
                </div>
                <div>
                  <span className="font-semibold text-gray-600">Market Cap:</span>
                  <p>₹{parsed.market_cap}</p>
                  <span className="font-semibold text-gray-600">Volume:</span>
                  <p>₹{parsed.volume}</p>
                </div>
              </div>
            );
          default:
            return <p>{description}</p>;
        }
      } catch {
        return <p>{description}</p>;
      }
    }

    return <p className="text-gray-700 leading-relaxed whitespace-pre-line">{description}</p>;
  };

  const getSourceColor = () => {
    switch ((source || "").toLowerCase()) {
      case "solr":
        return "from-blue-500 to-blue-600";
      case "mysql":
        return "from-orange-500 to-orange-600";
      case "mongo":
        return "from-green-500 to-green-600";
      default:
        return "from-purple-500 to-purple-600";
    }
  };

  return (
    <div className="group relative">
      <div className="absolute -inset-0.5 bg-gradient-to-r from-purple-600 to-pink-600 rounded-2xl blur opacity-0 group-hover:opacity-20 transition duration-300"></div>

      <div className="relative bg-white/90 backdrop-blur-sm rounded-2xl shadow-xl border border-white/20 p-6 hover:shadow-2xl transition-all duration-300 hover:-translate-y-1">
        <div className="flex justify-between items-start mb-4">
          <h3 className="text-xl font-bold text-gray-900 flex-1 mr-4 leading-tight">{title}</h3>
          <span className={`px-3 py-1 bg-gradient-to-r ${getSourceColor()} text-white text-xs font-bold rounded-full whitespace-nowrap`}>
            {source} {subsource && `(${subsource})`}
          </span>
        </div>

        <div className="mb-4">{renderContent()}</div>

        <div className="flex justify-between items-center text-sm text-gray-500">
          <div className="flex items-center gap-4">
            {timestamp && (
              <span className="flex items-center gap-1">
                <Clock className="w-3 h-3" />
                {new Date(timestamp).toLocaleDateString()}
              </span>
            )}
            {tags && (
              <span className="flex items-center gap-1">
                <span className="w-3 h-3 rounded-full bg-gray-300"></span>
                {tags}
              </span>
            )}
          </div>

          {url && (
            <a
              href={url}
              target="_blank"
              rel="noopener noreferrer"
              className="flex items-center gap-1 text-blue-500 hover:text-blue-700 transition-colors"
            >
              <ExternalLink className="w-3 h-3" />
              Link
            </a>
          )}
        </div>
      </div>
    </div>
  );
};

export default ResultCard;
