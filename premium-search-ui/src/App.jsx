import React, { useState, useEffect, useMemo } from "react";
import Header from "./components/Header";
import SearchBar from "./components/SearchBar";
import SourceSidebar from "./components/SourceSidebar";
import SubsourceFilters from "./components/SubsourceFilters";
import ResultList from "./components/ResultList";
import Pagination from "./components/Pagination";

const App = () => {
  const [searchQuery, setSearchQuery] = useState("*");
  const [isLoading, setIsLoading] = useState(false);
  const [allResults, setAllResults] = useState([]);
  const [sourceCounts, setSourceCounts] = useState({});
  const [currentSource, setCurrentSource] = useState("all");
  const [currentSubsource, setCurrentSubsource] = useState("all");
  const [currentSort, setCurrentSort] = useState("default");
  const [currentPage, setCurrentPage] = useState(0);
  const [pageSize, setPageSize] = useState(20);
  const [totalPages, setTotalPages] = useState(0);
  const [totalItems, setTotalItems] = useState(0);

  const performSearch = () => {
    const queryToSearch = searchQuery.trim() || "*";
    setIsLoading(true);
    setAllResults([]);
    setSourceCounts({});

    // Mock API response
    setTimeout(() => {
      const mockData = {
        results: [
          {
            id: 1,
            title: "Advanced Machine Learning",
            description: "Guide to implementing ML algorithms",
            source: "solr",
            subsource: "books",
            url: "https://example.com",
            timestamp: "2024-01-15T10:30:00Z",
            tags: "AI, Machine Learning"
          },
          {
            id: 2,
            title: "Bitcoin Market Update",
            description: JSON.stringify({
              symbol: "BTC",
              price: "4200000",
              market_cap: "82B",
              volume: "15B"
            }),
            source: "mongo",
            subsource: "crypto",
            timestamp: "2024-01-15T09:15:00Z"
          },
          {
            id: 3,
            title: "MySQL Optimization",
            description: "Best practices for scaling MySQL",
            source: "mysql",
            url: "https://example.com/mysql",
            timestamp: "2024-01-14T16:45:00Z",
            tags: "MySQL, DB"
          }
        ],
        sourceCounts: { solr: 45, mysql: 23, mongo: 67 }
      };

      setAllResults(mockData.results || []);
      setSourceCounts(mockData.sourceCounts || {});
      setIsLoading(false);
    }, 1000);
  };

  useEffect(() => {
    performSearch();
  }, [searchQuery, currentSort]);

  useEffect(() => {
    setCurrentSubsource("all");
    setCurrentPage(0);
  }, [currentSource]);

  const filteredResults = useMemo(() => {
    let results = [...allResults];
    if (currentSource !== "all") results = results.filter(r => r.source?.toLowerCase() === currentSource);
    if (currentSubsource !== "all") results = results.filter(r => r.subsource?.toLowerCase() === currentSubsource);
    return results;
  }, [allResults, currentSource, currentSubsource]);

  const paginatedResults = useMemo(() => {
    const start = currentPage * pageSize;
    return filteredResults.slice(start, start + pageSize);
  }, [filteredResults, currentPage, pageSize]);

  useEffect(() => {
    const pages = Math.ceil(filteredResults.length / pageSize);
    setTotalPages(pages);
    setTotalItems(filteredResults.length);
    if (currentPage >= pages && pages > 0) setCurrentPage(0);
  }, [filteredResults.length, pageSize, currentPage]);

  const dynamicSubsourceCounts = useMemo(() => {
    const counts = {};
    const sourceFiltered = currentSource === "all"
      ? allResults
      : allResults.filter(r => r.source?.toLowerCase() === currentSource);
    sourceFiltered.forEach(result => {
      const subsource = result.subsource || result.source || "unknown";
      counts[subsource] = (counts[subsource] || 0) + 1;
    });
    return counts;
  }, [allResults, currentSource]);

  const handleKeyPress = (e) => {
    if (e.key === "Enter") {
      setCurrentPage(0);
      performSearch();
    }
  };

  return (
    <div className="min-h-screen bg-gradient-to-br from-slate-50 via-blue-50 to-indigo-100">
      <Header />

      <div className="max-w-7xl mx-auto px-6 py-12">
        <div className="mb-12">
          <SearchBar
            searchQuery={searchQuery}
            setSearchQuery={setSearchQuery}
            performSearch={performSearch}
            handleKeyPress={handleKeyPress}
            currentSort={currentSort}
            setCurrentSort={setCurrentSort}
          />
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-4 gap-8">
          <div className="lg:col-span-1">
            <SourceSidebar
              currentSource={currentSource}
              setCurrentSource={setCurrentSource}
              sourceCounts={sourceCounts}
              totalResults={totalItems}
            />
          </div>

          <div className="lg:col-span-3">
            <div className="bg-white/80 backdrop-blur-xl rounded-2xl shadow-xl border border-white/20 overflow-hidden">
              <div className="px-8 py-6 border-b border-gray-100 bg-gradient-to-r from-gray-50 to-white">
                <div className="flex flex-col lg:flex-row justify-between items-start lg:items-center gap-4">
                  <div className="text-lg font-semibold text-gray-800">
                    Found <span className="text-purple-600">{filteredResults.length}</span> results
                    {currentSource !== "all" && (
                      <span className="text-gray-600 ml-2">
                        in <span className="font-medium">{currentSource}</span>
                        {currentSubsource !== "all" && (
                          <> → <span className="font-medium">{currentSubsource}</span></>
                        )}
                      </span>
                    )}
                  </div>

                  <SubsourceFilters
                    subsourceCounts={dynamicSubsourceCounts}
                    currentSubsource={currentSubsource}
                    setCurrentSubsource={setCurrentSubsource}
                    isVisible={Object.keys(dynamicSubsourceCounts).length > 1}
                  />
                </div>
              </div>

              <div className="p-8">
                <ResultList results={paginatedResults} isLoading={isLoading} />

                {totalPages > 1 && (
                  <Pagination
                    currentPage={currentPage}
                    totalPages={totalPages}
                    onPageChange={setCurrentPage}
                    pageSize={pageSize}
                    onPageSizeChange={setPageSize}
                  />
                )}
              </div>
            </div>
          </div>
        </div>
      </div>

      <style jsx="true">{`
        @keyframes blob {
          0% {
            transform: translate(0px, 0px) scale(1);
          }
          33% {
            transform: translate(30px, -50px) scale(1.1);
          }
          66% {
            transform: translate(-20px, 20px) scale(0.9);
          }
          100% {
            transform: translate(0px, 0px) scale(1);
          }
        }
        .animate-blob {
          animation: blob 7s infinite;
        }
        .animation-delay-2000 {
          animation-delay: 2s;
        }
        .animation-delay-4000 {
          animation-delay: 4s;
        }
      `}</style>
    </div>
  );
};

export default App;
