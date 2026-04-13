import React, { useState } from 'react';
import { searchProperties } from '../services/api';
import ResultCard from '../components/ResultCard';

function SearchPage() {
  const [name, setName] = useState('');
  const [state, setState] = useState('ALL');
  const [results, setResults] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);

  const handleSearch = async (e) => {
    e.preventDefault();
    if (!name.trim()) return;

    setLoading(true);
    setError(null);
    try {
      const data = await searchProperties(name.trim(), state);
      setResults(data);
    } catch (err) {
      setError(err.response?.data?.error || 'Search failed. Is the backend running on port 8080?');
      setResults(null);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div>
      {/* Hero Section */}
      <div className="hero">
        <h1>Find Your <span>Unclaimed Money</span></h1>
        <p>
          Search across California, Texas, and Illinois unclaimed property databases.
          Billions of dollars are waiting to be claimed.
        </p>

        <form className="search-form" onSubmit={handleSearch}>
          <input
            type="text"
            name="name"
            placeholder="Enter your name (e.g., John Smith)"
            value={name}
            onChange={(e) => setName(e.target.value)}
            autoFocus
          />
          <select value={state} onChange={(e) => setState(e.target.value)}>
            <option value="ALL">All States</option>
            <option value="CA">California</option>
            <option value="TX">Texas</option>
            <option value="IL">Illinois</option>
          </select>
          <button type="submit" disabled={loading || !name.trim()}>
            {loading ? 'Searching...' : 'Search'}
          </button>
        </form>
      </div>

      {/* Error */}
      {error && (
        <div style={{
          background: 'rgba(239,68,68,0.1)',
          border: '1px solid rgba(239,68,68,0.3)',
          borderRadius: '10px',
          padding: '16px',
          marginBottom: '20px',
          color: '#ef4444',
          fontSize: '14px'
        }}>
          {error}
        </div>
      )}

      {/* Loading */}
      {loading && (
        <div className="loading">
          <div className="spinner"></div>
          <p style={{ marginTop: '12px' }}>Searching databases...</p>
        </div>
      )}

      {/* Results */}
      {results && !loading && (
        <div>
          <div className="results-header">
            <h2>Search Results</h2>
            <span className="results-count">
              {results.totalResults} {results.totalResults === 1 ? 'match' : 'matches'} found
              {results.state !== 'ALL' && ` in ${results.state}`}
            </span>
          </div>

          {results.results.length === 0 ? (
            <div className="empty-state">
              <div className="icon">🔍</div>
              <p>
                No unclaimed property found for "{results.query}"
                {results.state !== 'ALL' && ` in ${results.state}`}.
                Try searching with a different name or removing the state filter.
              </p>
            </div>
          ) : (
            results.results.map((result) => (
              <ResultCard key={result.id} result={result} />
            ))
          )}
        </div>
      )}

      {/* Initial state */}
      {!results && !loading && !error && (
        <div className="empty-state">
          <div className="icon">💰</div>
          <p>
            Enter your name above to search for unclaimed property.
            Try "John Smith" to see sample results.
          </p>
        </div>
      )}
    </div>
  );
}

export default SearchPage;
