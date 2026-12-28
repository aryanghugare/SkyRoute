import { cn } from '@/lib/cn'

/**
 * The view from a window seat behind the wing, early in the morning. Decoration only. The sky fills
 * the parent; the wing keeps its size at the bottom right, so text above it always has clear sky.
 */
export function WingView({ className, wingClassName }) {
  return (
    <div
      className={cn('absolute inset-0 overflow-hidden', className)}
      style={{ backgroundImage: 'linear-gradient(#1b54c8, #6fa8ee 60%, #ffd5c2 88%)' }}
      aria-hidden
    >
      <svg
        viewBox="0 250 1440 470"
        className={cn(
          'absolute -right-48 bottom-0 w-4xl max-w-none overflow-visible md:right-0 md:w-[clamp(56rem,100%,90rem)]',
          wingClassName,
        )}
      >
        <defs>
          <linearGradient id="wing-top" x1="1" y1="0" x2="0" y2="0">
            <stop offset="0" stopColor="#f7f9fc" />
            <stop offset="1" stopColor="#c9d6ea" />
          </linearGradient>
          <linearGradient id="wing-tip" x1="0" y1="0" x2="1" y2="1">
            <stop offset="0" stopColor="#ff7a5c" />
            <stop offset="1" stopColor="#d2381b" />
          </linearGradient>
        </defs>
        <circle cx="560" cy="560" r="150" fill="#fff1e6" opacity="0.45" />
        <circle cx="560" cy="560" r="78" fill="#fffaf3" />
        {/* clouds, far to near; a second set continues them on very wide screens */}
        {[-1440, 0].map((x) => (
          <g key={x} transform={`translate(${x} 0)`}>
            <path
              d="M0 592c70-26 120-10 170-24 70-20 130-8 190 6 80-30 170-26 250-4 90-28 200-24 290 2 80-26 180-22 260 0 90-26 190-20 280 20v128H0Z"
              fill="#ffe9de"
            />
            <path
              d="M0 640c90-34 170-22 240-4 60-40 170-44 250-6 90-30 190-24 270 6 80-40 210-38 290-2 110-34 250-30 390 6v80H0Z"
              fill="#f4f8ff"
            />
          </g>
        ))}
        {/* wing: shadow side, top, leading edge, flaps */}
        <path d="M1440 470 742 398l-46 8 744 206Z" fill="#7f97bd" />
        <path d="M1440 372C1200 384 930 390 716 394l-22 12c250 40 500 90 746 152Z" fill="url(#wing-top)" />
        <path d="M1440 372C1200 384 930 390 716 394l-6 4c230-2 480-6 730-12Z" fill="#ffffff" />
        <path
          d="M1440 512C1230 466 1000 428 800 404M1130 456l18-68M940 424l12-32"
          fill="none"
          stroke="#8fa5c8"
          strokeWidth="3"
        />
        <path d="M1440 476c-90-20-180-37-270-52l-6 22c92 17 184 37 276 59Z" fill="#b4c4de" />
        {/* engine under the wing */}
        <path d="M1246 548c-10 44 20 82 74 92l120 18V520l-150-6c-22 2-38 14-44 34Z" fill="#dfe8f5" />
        <path d="M1246 548c-10 44 20 82 74 92l14 2c-38-30-44-86-14-126l-30-2c-22 2-38 14-44 34Z" fill="#1b54c8" />
        {/* winglet */}
        <path d="M694 406c-14-38-40-92-66-126l26-2c34 32 62 78 76 116l-14 10Z" fill="url(#wing-tip)" />
        <path d="M654 278c34 32 62 78 76 116l-8 2c-16-42-42-86-74-117Z" fill="#ffb09c" />
      </svg>
    </div>
  )
}
