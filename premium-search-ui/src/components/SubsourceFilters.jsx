import React from "react";

const SubsourceFilters = ({ subsourceCounts, currentSubsource, setCurrentSubsource, isVisible }) => {
  if (!isVisible || !subsourceCounts || Object.keys(subsourceCounts).length === 0) return null;

  const totalCount = Object.values(subsourceCounts).reduce((sum, count) => sum + count, 0);
  const filters = Object.entries(subsourceCounts).sort((a, b) => a[0].localeCompare(b[0]));

  return (
    <div className="flex gap-2 flex-wrap">
      <button
        onClick={() => setCurrentSubsource("all")}
        className={`px-4 py-2 rounded-full font-medium transition-all duration-300 ${
          currentSubsource === "all"
            ? "bg-gradient-to-r from-indigo-500 to-purple-500 text-white shadow-lg"
            : "bg-white/80 text-gray-600 hover:bg-white/90 shadow-md"
        }`}
      >
        All <span className="ml-1 text-xs opacity-80">({totalCount})</span>
      </button>

      {filters.map(([name, count]) => (
        <button
          key={name}
          onClick={() => setCurrentSubsource(name.toLowerCase())}
          className={`px-4 py-2 rounded-full font-medium transition-all duration-300 capitalize ${
            currentSubsource === name.toLowerCase()
              ? "bg-gradient-to-r from-blue-500 to-cyan-500 text-white shadow-lg"
              : "bg-white/80 text-gray-600 hover:bg-white/90 shadow-md"
          }`}
        >
          {name} <span className="ml-1 text-xs opacity-80">({count})</span>
        </button>
      ))}
    </div>
  );
};

export default SubsourceFilters;
