import React from 'react';
import { parseHighlightedExcerpt } from '../utils/searchFormatting';

interface HighlightedExcerptProps {
  text: string;
}

/**
 * Safely renders PostgreSQL ts_headline `<mark>...</mark>` highlights without innerHTML injection.
 */
export function HighlightedExcerpt({ text }: HighlightedExcerptProps) {
  const parts = parseHighlightedExcerpt(text);

  return (
    <span>
      {parts.map((part, index) =>
        part.highlighted ? (
          <mark key={index} className="bg-amber-200 text-gray-900 px-0.5 rounded font-medium">
            {part.text}
          </mark>
        ) : (
          <React.Fragment key={index}>{part.text}</React.Fragment>
        )
      )}
    </span>
  );
}
