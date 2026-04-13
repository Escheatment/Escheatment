import React from 'react';

function ResultCard({ result }) {
  const {
    firstName, middleName, lastName, fullNameRaw,
    city, state, sourceState, propertyType, reportedAmount,
    holderName, confidenceScore, claimUrl
  } = result;

  const displayName = [firstName, middleName, lastName].filter(Boolean).join(' ') || fullNameRaw || 'Unknown';

  const formatAmount = (amount) => {
    if (!amount) return 'Amount not reported';
    return '$' + Number(amount).toLocaleString('en-US', {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2
    });
  };

  const formatPropertyType = (type) => {
    if (!type) return 'Unknown';
    return type.replace(/_/g, ' ').toLowerCase()
      .replace(/\b\w/g, c => c.toUpperCase());
  };

  const getConfidenceClass = (score) => {
    if (score >= 0.9) return 'confidence-high';
    if (score >= 0.75) return 'confidence-medium';
    return 'confidence-low';
  };

  const getConfidenceLabel = (score) => {
    if (score >= 0.9) return 'High Match';
    if (score >= 0.75) return 'Medium Match';
    return 'Possible Match';
  };

  const handleClaim = () => {
    if (claimUrl) {
      window.open(claimUrl, '_blank', 'noopener,noreferrer');
    }
  };

  return (
    <div className="result-card">
      <div className="result-top">
        <div>
          <div className="result-name">{displayName}</div>
          <div style={{ fontSize: '13px', color: 'var(--text-muted)', marginTop: '2px' }}>
            {holderName && `Reported by ${holderName}`}
          </div>
        </div>
        <div className="result-amount">
          {formatAmount(reportedAmount)}
        </div>
      </div>

      <div className="result-details">
        <div className="result-detail">
          <span className="label">State:</span> {sourceState}
        </div>
        <div className="result-detail">
          <span className="label">Type:</span> {formatPropertyType(propertyType)}
        </div>
        {city && (
          <div className="result-detail">
            <span className="label">City:</span> {city}{state ? `, ${state}` : ''}
          </div>
        )}
      </div>

      <div className="result-bottom">
        <span className={`confidence-badge ${getConfidenceClass(confidenceScore)}`}>
          {getConfidenceLabel(confidenceScore)} ({Math.round(confidenceScore * 100)}%)
        </span>
        <button className="claim-btn" onClick={handleClaim}>
          Claim This Property
        </button>
      </div>
    </div>
  );
}

export default ResultCard;
