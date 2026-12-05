interface IslandLogoProps {
  compact?: boolean;
}

export function IslandLogo({ compact = false }: IslandLogoProps) {
  return (
    <div className="inline-flex items-center gap-2.5 select-none">
      <svg
        width="40"
        height="40"
        viewBox="0 0 48 48"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
        className="shrink-0 drop-shadow-sm"
        aria-label="OyunAdası ikonu"
      >
        {/* Pastel gökyüzü çemberi */}
        <circle cx="24" cy="24" r="22" fill="#E9DFFF" stroke="#9B7BFF" strokeWidth="2" />
        {/* Deniz dalgası */}
        <path
          d="M6 34C10 31.5 14 31.5 18 34C22 36.5 26 36.5 30 34C34 31.5 38 31.5 42 34V37C38 42 31.5 45 24 45C16.5 45 10 42 6 37V34Z"
          fill="#A7F3D0"
        />
        {/* Tropikal ada kumu */}
        <path
          d="M11 34C13.5 28.5 18.5 26 24 26C29.5 26 34.5 28.5 37 34H11Z"
          fill="#FFD97A"
        />
        {/* Palmiye gövdesi */}
        <path
          d="M21 27C21 21 23 16 25 13"
          stroke="#2D2A4F"
          strokeWidth="2.4"
          strokeLinecap="round"
        />
        {/* Palmiye yaprakları */}
        <path
          d="M25 13C21 10 16 11 14 14C18 14 21 14 25 13Z"
          fill="#6EE7B7"
          stroke="#2D2A4F"
          strokeWidth="1.4"
          strokeLinejoin="round"
        />
        <path
          d="M25 13C28 9 33 10 35 13C31 13 28 13.5 25 13Z"
          fill="#6EE7B7"
          stroke="#2D2A4F"
          strokeWidth="1.4"
          strokeLinejoin="round"
        />
        <path
          d="M25 13C24 8 27 6 30 7C28 9.5 26.5 11.5 25 13Z"
          fill="#A7F3D0"
          stroke="#2D2A4F"
          strokeWidth="1.4"
          strokeLinejoin="round"
        />
        {/* Küçük oyun kumandası rozeti */}
        <rect
          x="22"
          y="23"
          width="15"
          height="10"
          rx="5"
          fill="#9B7BFF"
          stroke="#2D2A4F"
          strokeWidth="1.5"
        />
        <path d="M26 28H29M27.5 26.5V29.5" stroke="#FFFFFF" strokeWidth="1.5" strokeLinecap="round" />
        <circle cx="32.5" cy="27.2" r="1" fill="#FFB8C8" />
        <circle cx="34.2" cy="28.8" r="1" fill="#FFD97A" />
      </svg>

      {!compact && (
        <div className="leading-tight">
          <span className="block text-lg font-bold tracking-tight text-[#2D2A4F]">
            Oyun<span className="text-[#9B7BFF]">Adası</span>
          </span>
          <span className="block text-[11px] font-medium text-[#2D2A4F]/65">
            Bir ada, sınırsız oyun
          </span>
        </div>
      )}
    </div>
  );
}
