import React, { useState, useEffect } from 'react';
import { getStats, getIngestionJobs, triggerIngestion, triggerAllIngestion } from '../services/api';

function AdminPage() {
  const [stats, setStats] = useState(null);
  const [jobs, setJobs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [ingesting, setIngesting] = useState({});
  const [error, setError] = useState(null);

  const loadData = async () => {
    try {
      const [statsData, jobsData] = await Promise.all([
        getStats(),
        getIngestionJobs()
      ]);
      setStats(statsData);
      setJobs(jobsData);
      setError(null);
    } catch (err) {
      setError('Failed to load data. Is the backend running on port 8080?');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => { loadData(); }, []);

  const handleIngest = async (stateCode) => {
    setIngesting(prev => ({ ...prev, [stateCode]: true }));
    try {
      await triggerIngestion(stateCode);
      await loadData();
    } catch (err) {
      setError(`Ingestion failed for ${stateCode}: ${err.message}`);
    } finally {
      setIngesting(prev => ({ ...prev, [stateCode]: false }));
    }
  };

  const handleIngestAll = async () => {
    setIngesting(prev => ({ ...prev, ALL: true }));
    try {
      await triggerAllIngestion();
      await loadData();
    } catch (err) {
      setError(`Full ingestion failed: ${err.message}`);
    } finally {
      setIngesting(prev => ({ ...prev, ALL: false }));
    }
  };

  if (loading) {
    return (
      <div className="loading">
        <div className="spinner"></div>
        <p style={{ marginTop: '12px' }}>Loading dashboard...</p>
      </div>
    );
  }

  const formatNumber = (n) => n ? Number(n).toLocaleString() : '0';
  const formatAmount = (n) => n ? '$' + Number(n).toLocaleString('en-US', { minimumFractionDigits: 2 }) : '$0.00';

  return (
    <div>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: '24px' }}>
        <h1 style={{ fontSize: '24px', fontWeight: '700' }}>Admin Dashboard</h1>
        <button
          className="ingest-btn"
          onClick={handleIngestAll}
          disabled={ingesting.ALL}
          style={{ padding: '10px 20px', fontSize: '13px' }}
        >
          {ingesting.ALL ? 'Ingesting...' : 'Re-ingest All States'}
        </button>
      </div>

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

      {/* Summary Stats */}
      {stats && (
        <div className="stats-grid">
          <div className="stat-card">
            <div className="stat-value">{formatNumber(stats.totalRecords)}</div>
            <div className="stat-label">Total Records</div>
          </div>
          <div className="stat-card">
            <div className="stat-value">{formatAmount(stats.totalReportedAmount)}</div>
            <div className="stat-label">Total Reported Value</div>
          </div>
          <div className="stat-card">
            <div className="stat-value">{stats.activeStates}</div>
            <div className="stat-label">Active States</div>
          </div>
          <div className="stat-card">
            <div className="stat-value">{stats.byPropertyType?.length || 0}</div>
            <div className="stat-label">Property Types</div>
          </div>
        </div>
      )}

      {/* State Cards */}
      <h2 style={{ fontSize: '18px', fontWeight: '600', marginBottom: '16px' }}>State Data Sources</h2>
      {stats && (
        <div className="state-grid">
          {stats.states?.map(s => (
            <div key={s.stateCode} className="state-card">
              <h3>{s.stateName} ({s.stateCode})</h3>
              <div className="state-info">Records: {formatNumber(s.totalRecords)}</div>
              <div className="state-info">
                Last ingestion: {s.lastIngestion
                  ? new Date(s.lastIngestion).toLocaleString()
                  : 'Never'}
              </div>
              <div className="state-info">
                Status: {s.active
                  ? <span style={{ color: 'var(--success)' }}>Active</span>
                  : <span style={{ color: 'var(--text-muted)' }}>Inactive</span>
                }
              </div>
              <div style={{ display: 'flex', gap: '8px' }}>
                <button
                  className="ingest-btn"
                  onClick={() => handleIngest(s.stateCode)}
                  disabled={ingesting[s.stateCode]}
                >
                  {ingesting[s.stateCode] ? 'Running...' : 'Re-ingest'}
                </button>
                {s.claimUrl && (
                  <a
                    href={s.claimUrl}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="ingest-btn"
                    style={{ textDecoration: 'none', textAlign: 'center' }}
                  >
                    State Portal
                  </a>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      {/* Per-type breakdown */}
      {stats?.byPropertyType && stats.byPropertyType.length > 0 && (
        <>
          <h2 style={{ fontSize: '18px', fontWeight: '600', marginBottom: '16px' }}>
            Records by Property Type
          </h2>
          <div className="stats-grid" style={{ marginBottom: '32px' }}>
            {stats.byPropertyType.map(pt => (
              <div key={pt.propertyType} className="stat-card">
                <div className="stat-value" style={{ fontSize: '20px' }}>
                  {formatNumber(pt.count)}
                </div>
                <div className="stat-label">
                  {pt.propertyType.replace(/_/g, ' ').toLowerCase()
                    .replace(/\b\w/g, c => c.toUpperCase())}
                </div>
              </div>
            ))}
          </div>
        </>
      )}

      {/* Ingestion Jobs */}
      <h2 style={{ fontSize: '18px', fontWeight: '600', marginBottom: '8px' }}>Recent Ingestion Jobs</h2>
      {jobs.length === 0 ? (
        <p style={{ color: 'var(--text-muted)', fontSize: '14px' }}>No ingestion jobs yet.</p>
      ) : (
        <table className="jobs-table">
          <thead>
            <tr>
              <th>ID</th>
              <th>State</th>
              <th>Status</th>
              <th>Processed</th>
              <th>Inserted</th>
              <th>Updated</th>
              <th>Skipped</th>
              <th>Started</th>
            </tr>
          </thead>
          <tbody>
            {jobs.map(job => (
              <tr key={job.id}>
                <td>{job.id}</td>
                <td>{job.stateCode}</td>
                <td>
                  <span className={`status-badge status-${job.status}`}>{job.status}</span>
                </td>
                <td>{formatNumber(job.recordsProcessed)}</td>
                <td>{formatNumber(job.recordsInserted)}</td>
                <td>{formatNumber(job.recordsUpdated)}</td>
                <td>{formatNumber(job.recordsSkipped)}</td>
                <td>{job.startedAt ? new Date(job.startedAt).toLocaleString() : '-'}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </div>
  );
}

export default AdminPage;
