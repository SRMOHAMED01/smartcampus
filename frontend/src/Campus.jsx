import React from 'react'

export default function Campus() {
  return (
    <svg viewBox="0 0 620 420" fill="none" aria-hidden="true" className="campus">
      <circle cx="414" cy="139" r="100" fill="#ffda88" />
      <path fill="#ac9be5" d="M0 222 100 168 157 194 335 90 410 165 491 128 620 192V420H0Z" />
      <path fill="#8c7ad2" d="M0 266 182 184 303 229 430 177 620 245V420H0Z" />
      <path
        stroke="#352866"
        strokeWidth="3"
        strokeLinecap="round"
        d="M130 100q13-4 20 6 3-12 17-14m10-25q9-3 15 5 4-9 12-9m266 41q9-3 15 5 4-9 12-9"
      />
      <path fill="#f8aa84" d="M0 228 229 177V390H0z" />
      <path fill="#ffdfb8" d="M337 199H620V352H337z" />
      <path fill="#e17d69" d="M337 197H620V210H337z" />
      {Array.from({ length: 6 }, (_, i) => (
        <g key={i} transform={'translate(' + (356 + i * 48) + ' 233)'}>
          <path fill="#65488b" d="M0 120V25Q0 9 18 0Q36 9 36 25V120Z" />
          <path fill="#3d336b" d="M0 120V25Q0 9 18 0L25 5Q11 14 11 27V120Z" />
        </g>
      ))}
      <path fill="#f9bd93" d="M189 125H362V357H189Z" />
      <path fill="#ffe1ba" d="M225 125H362V357H225Z" />
      <path fill="#65488b" d="M247 359V246Q247 206 294 183Q340 206 340 246V359Z" />
      <path fill="#342b63" d="M247 359V246Q247 206 294 183L304 189Q263 211 263 248V359Z" />
      <path fill="#d66c60" d="M179 113H372V128H179Z" />
      <path stroke="#bf6b5c" strokeWidth="9" strokeDasharray="7 7" d="M229 148H361" />
      {Array.from({ length: 5 }, (_, i) => (
        <path
          key={i}
          transform={'translate(' + (12 + i * 35) + ' 250)'}
          fill="#433873"
          d="M0 90V0L22-5V90Z"
        />
      ))}
      <path fill="#8071bc" d="M0 352H620V420H0Z" />
      <path fill="#ffd1a5" d="M241 352H347L521 420H100Z" />
      <path fill="#dc8871" d="M226 359H366V366H226ZM206 373H386V381H206Z" />
      {[53, 139, 529, 582].map((x, i) => (
        <g key={x} transform={'translate(' + x + ' ' + (i % 2 ? 35 : 0) + ')'}>
          <path stroke="#322855" strokeWidth="8" d="M0 238V347" />
          <ellipse cy="227" rx="29" ry="99" fill="#225956" />
          <path fill="#397d69" d="M0 128C-38 137-38 315 0 326Z" />
        </g>
      ))}
      <path
        fill="#28264d"
        d="M0 337Q62 312 81 354Q178 329 193 395L118 420H0ZM620 318Q576 301 557 344Q497 321 476 365Q422 364 408 420H620Z"
      />
    </svg>
  )
}
