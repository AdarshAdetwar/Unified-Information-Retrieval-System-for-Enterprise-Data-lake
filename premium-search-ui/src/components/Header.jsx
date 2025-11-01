import React from "react";

const Header = () => {
  return (
    <div className="relative overflow-hidden bg-gradient-to-br from-indigo-900 via-purple-900 to-pink-800">
      <div className="absolute inset-0">
        <div className="absolute top-0 -left-4 w-72 h-72 bg-purple-300 rounded-full mix-blend-multiply filter blur-xl opacity-70 animate-blob"></div>
        <div className="absolute top-0 -right-4 w-72 h-72 bg-yellow-300 rounded-full mix-blend-multiply filter blur-xl opacity-70 animate-blob animation-delay-2000"></div>
        <div className="absolute -bottom-8 left-20 w-72 h-72 bg-pink-300 rounded-full mix-blend-multiply filter blur-xl opacity-70 animate-blob animation-delay-4000"></div>
      </div>
      <div className="relative px-8 py-16 text-center">
        <h1 className="text-5xl font-bold text-white mb-4 tracking-tight">
          <span className="bg-gradient-to-r from-white to-purple-200 bg-clip-text text-transparent">
            Enterprise Data Lake
          </span>
        </h1>
        <p className="text-xl text-purple-100 font-light max-w-2xl mx-auto">
          Unified intelligent search across all your enterprise data sources with AI-powered insights
        </p>
      </div>
    </div>
  );
};

export default Header;
