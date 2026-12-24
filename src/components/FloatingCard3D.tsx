import { useRef, useState, type ReactNode } from 'react';

interface FloatingCard3DProps {
  children: ReactNode;
  className?: string;
  wrapperClassName?: string;
  maxTilt?: number;
  floatVariant?: 'a' | 'b' | 'none';
  enable3D?: boolean;
  baseRotateY?: number;
  baseRotateX?: number;
}

export function FloatingCard3D({
  children,
  className = '',
  wrapperClassName = '',
  maxTilt = 4.5,
  floatVariant = 'a',
  enable3D = true,
  baseRotateY = 0,
  baseRotateX = 0,
}: FloatingCard3DProps) {
  const cardRef = useRef<HTMLDivElement>(null);
  const [tilt, setTilt] = useState({ rx: baseRotateX, ry: baseRotateY, hovering: false });

  const handleMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!enable3D || e.pointerType !== 'mouse' || !cardRef.current) return;
    const target = e.target as HTMLElement | null;
    if (target && target.closest('button, input, select, textarea, a, [role="button"]')) {
      if (tilt.hovering) {
        setTilt({ rx: baseRotateX, ry: baseRotateY, hovering: false });
      }
      return;
    }
    const rect = cardRef.current.getBoundingClientRect();
    const px = (e.clientX - rect.left) / Math.max(rect.width, 1) - 0.5;
    const py = (e.clientY - rect.top) / Math.max(rect.height, 1) - 0.5;
    setTilt({
      rx: baseRotateX - py * maxTilt * 2,
      ry: baseRotateY + px * maxTilt * 2,
      hovering: true,
    });
  };

  const handleLeave = () => {
    if (tilt.hovering || tilt.rx !== baseRotateX || tilt.ry !== baseRotateY) {
      setTilt({ rx: baseRotateX, ry: baseRotateY, hovering: false });
    }
  };

  const floatClass =
    !enable3D || floatVariant === 'none'
      ? ''
      : floatVariant === 'a'
        ? 'float-a'
        : 'float-b';

  return (
    <div className={`${enable3D ? 'preserve-3d' : ''} ${floatClass} ${wrapperClassName}`}>
      <div
        ref={cardRef}
        onPointerMove={enable3D ? handleMove : undefined}
        onPointerLeave={enable3D ? handleLeave : undefined}
        className={`obsidian-panel rounded-2xl transition-transform duration-300 ease-[cubic-bezier(0.16,1,0.3,1)] ${className}`}
        style={{
          transform: enable3D
            ? `rotateX(${tilt.rx.toFixed(2)}deg) rotateY(${tilt.ry.toFixed(2)}deg) translateZ(${tilt.hovering ? 12 : 0}px)`
            : undefined,
        }}
      >
        {children}
      </div>
    </div>
  );
}
