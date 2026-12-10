import React, { useState } from 'react';
import type { IiifManifestRecord } from '../types/interoperability';
import { formatIiifDimensions } from '../utils/interoperabilityUtils';

interface Props {
  manifest: IiifManifestRecord;
}

export const IiifViewer: React.FC<Props> = ({ manifest }) => {
  const [canvasIndex, setCanvasIndex] = useState(0);
  const [zoomPercent, setZoomPercent] = useState(100);
  const [imgError, setImgError] = useState(false);

  const activeCanvas = manifest.canvases[canvasIndex];

  function handleCanvasChange(next: number) {
    setImgError(false);
    setCanvasIndex(next);
  }

  return (
    <div className="bg-white border border-slate-200 rounded-xl p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <h3 className="text-lg font-semibold text-slate-900">{manifest.label}</h3>
          <p className="text-xs text-slate-500">
            {manifest.iiifVersion} · {manifest.canvasCount} canvases · Attribution:{' '}
            {manifest.attribution || 'External Institution'}
          </p>
        </div>
        <a
          href={manifest.manifestUrl}
          target="_blank"
          rel="noopener noreferrer"
          className="text-xs text-indigo-700 hover:underline font-medium"
        >
          Open Original Manifest →
        </a>
      </div>

      {manifest.licenseUrl && (
        <div className="p-2.5 bg-amber-50 text-amber-900 text-xs rounded border border-amber-200">
          Rights / License: <span className="font-mono break-all">{manifest.licenseUrl}</span> — External media is
          rendered from source attribution without automatic copying.
        </div>
      )}

      {activeCanvas ? (
        <div className="space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
            <div className="font-medium text-slate-800">
              Canvas {canvasIndex + 1} of {manifest.canvases.length}: {activeCanvas.label} (
              {formatIiifDimensions(activeCanvas)})
            </div>
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => setZoomPercent((z) => Math.max(50, z - 25))}
                className="px-2 py-1 border border-slate-300 rounded"
              >
                - Zoom
              </button>
              <span className="font-mono">{zoomPercent}%</span>
              <button
                type="button"
                onClick={() => setZoomPercent((z) => Math.min(200, z + 25))}
                className="px-2 py-1 border border-slate-300 rounded"
              >
                + Zoom
              </button>
              <button
                type="button"
                disabled={canvasIndex === 0}
                onClick={() => handleCanvasChange(canvasIndex - 1)}
                className="px-2 py-1 border border-slate-300 rounded disabled:opacity-40"
              >
                Prev
              </button>
              <button
                type="button"
                disabled={canvasIndex >= manifest.canvases.length - 1}
                onClick={() => handleCanvasChange(canvasIndex + 1)}
                className="px-2 py-1 border border-slate-300 rounded disabled:opacity-40"
              >
                Next
              </button>
            </div>
          </div>

          <div className="overflow-auto bg-slate-900 rounded-lg p-4 flex justify-center min-h-[260px]">
            {activeCanvas.imageUrl && !imgError ? (
              <img
                src={activeCanvas.imageUrl}
                alt={activeCanvas.label}
                style={{ width: `${zoomPercent}%`, maxWidth: 'none' }}
                className="rounded shadow object-contain"
                onError={() => setImgError(true)}
              />
            ) : (
              <div className="text-slate-300 text-sm self-center">
                Image preview unavailable offline or blocked by CORS (Image URL:{' '}
                {activeCanvas.imageUrl || activeCanvas.imageServiceUrl || 'none'}).
              </div>
            )}
          </div>
        </div>
      ) : (
        <p className="text-sm text-slate-500">Manifest validated without image canvases.</p>
      )}
    </div>
  );
};
